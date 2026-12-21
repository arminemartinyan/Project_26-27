package am.cropmarket;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import am.cropmarket.domain.*;
import am.cropmarket.repo.*;
import org.springframework.jdbc.core.JdbcTemplate;
import am.cropmarket.service.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Runs against a real PostgreSQL database. The scheduled worker is slowed down so tests call it directly. */
@SpringBootTest(properties = "market.worker-delay-ms=3600000")
@AutoConfigureMockMvc
class MarketFlowTest {
    @Autowired PoolService pools;
    @Autowired ContractService contracts;
    @Autowired PoolRepository poolRepo;
    @Autowired BuyerRepository buyers;
    @Autowired SupplierRepository suppliers;
    @Autowired ContributionRepository contributions;
    @Autowired EscrowRepository escrows;
    @Autowired NotificationRepository notifications;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired VerificationService verification;

    final LocalDate harvest = LocalDate.of(2030, 6, 1);

    Long buyer(String balance) {
        Buyer b = new Buyer();
        b.name = "Test buyer";
        b.balance = new BigDecimal(balance);
        return buyers.save(b).id;
    }

    Long supplier() {
        Supplier s = new Supplier();
        s.name = "Test farm";
        s.region = "Lori";
        return suppliers.save(s).id;
    }

    Pool tomatoPool(Long buyerId, int targetKg) {
        return pools.open(buyerId, 1L, BigDecimal.valueOf(targetKg), harvest, harvest.plusDays(1));
    }

    Pool reload(Pool p) { return poolRepo.findById(p.id).orElseThrow(); }

    static void same(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "actual " + actual);
    }

    @Test void joiningRepricesAndFillingExecutesContractOnce() {
        Long b = buyer("500000");
        Pool p = tomatoPool(b, 1000);
        same("400", p.unitPrice);
        same("380", pools.join(p.id, supplier(), new BigDecimal("600")).unitPrice);
        Pool full = pools.join(p.id, supplier(), new BigDecimal("400"));
        same("360", full.unitPrice);
        assertEquals(PoolStatus.TARGET_REACHED, full.status);

        contracts.execute(p.id);
        contracts.execute(p.id); // second call must change nothing

        assertEquals(PoolStatus.CONTRACTED, reload(p).status);
        same("72000", escrows.findByPoolId(p.id).orElseThrow().amount);
        same("428000", buyers.findById(b).orElseThrow().balance);
        assertEquals(3, notifications.findByPoolIdOrderById(p.id).size());
    }

    @Test void insufficientBalanceFailsEscrowThenSucceedsAfterTopUp() {
        Long b = buyer("100");
        Pool p = tomatoPool(b, 100);
        pools.join(p.id, supplier(), new BigDecimal("100"));
        contracts.execute(p.id);
        assertEquals(PoolStatus.ESCROW_FAILED, reload(p).status);
        assertTrue(escrows.findByPoolId(p.id).isEmpty());

        contracts.topUp(b, new BigDecimal("100000"));
        contracts.execute(p.id);
        assertEquals(PoolStatus.CONTRACTED, reload(p).status);
    }

    @Test void sameSupplierCannotJoinTwice() {
        Pool p = tomatoPool(buyer("0"), 1000);
        Long s = supplier();
        pools.join(p.id, s, BigDecimal.TEN);
        assertThrows(MarketException.class, () -> pools.join(p.id, s, BigDecimal.TEN));
        same("10", reload(p).pooledKg);
    }

    @Test void concurrentJoinsLoseNoVolume() throws Exception {
        Pool p = tomatoPool(buyer("0"), 100000);
        List<Long> ids = IntStream.range(0, 20).mapToObj(i -> supplier()).toList();
        try (ExecutorService ex = Executors.newFixedThreadPool(8)) {
            List<Callable<Pool>> jobs = ids.stream()
                    .<Callable<Pool>>map(s -> () -> pools.join(p.id, s, new BigDecimal("50"))).toList();
            for (Future<Pool> f : ex.invokeAll(jobs)) f.get();
        }
        same("1000", reload(p).pooledKg);
        same("360", reload(p).unitPrice);
        assertEquals(20, contributions.findByPoolIdOrderById(p.id).size());
    }

    @Test void unfilledPoolExpiresAfterDeliveryDate() {
        Pool p = tomatoPool(buyer("0"), 1000);
        contracts.expire(p.id, harvest.plusDays(2));
        assertEquals(PoolStatus.EXPIRED, reload(p).status);
        assertThrows(MarketException.class, () -> pools.join(p.id, supplier(), BigDecimal.TEN));
    }

    @Test void invalidInputGivesReadableProblemDetail() throws Exception {
        mvc.perform(post("/api/pools/1/contributions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supplierId\":1,\"quantityKg\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("quantityKg: must be greater than 0"));
    }

    Pool contracted(Long b) {
        Pool p = tomatoPool(b, 1000);
        pools.join(p.id, supplier(), new BigDecimal("600"));
        pools.join(p.id, supplier(), new BigDecimal("400"));
        contracts.execute(p.id);
        return reload(p);
    }

    @Test void contractGetsNumberAndVerifies() {
        Pool p = contracted(buyer("500000"));
        assertTrue(p.contractNumber.startsWith("CP-"));
        var r = verification.verify(p.id);
        assertTrue(r.priceHistoryIntact());
        assertEquals(Boolean.TRUE, r.contractIntact());
        assertEquals(3, r.priceEntries());
    }

    @Test void tamperingWithPriceHistoryIsDetected() {
        Pool p = contracted(buyer("500000"));
        jdbc.update("update price_history set unit_price = 1 where pool_id = ? and pooled_kg = 600", p.id);
        var r = verification.verify(p.id);
        assertFalse(r.priceHistoryIntact());
        assertEquals(1, r.firstBrokenEntry());
    }

    @Test void tamperingWithContractedPriceIsDetected() {
        Pool p = contracted(buyer("500000"));
        jdbc.update("update pool set unit_price = 100 where id = ?", p.id);
        assertEquals(Boolean.FALSE, verification.verify(p.id).contractIntact());
    }

    @Test void deliveryChargesRemainderAndReleasesEscrow() {
        Long b = buyer("500000");
        Pool p = contracted(b);                       // total 360000, deposit 72000
        contracts.confirmDelivery(p.id);
        assertEquals(PoolStatus.DELIVERED, reload(p).status);
        same("140000", buyers.findById(b).orElseThrow().balance);
        assertEquals("RELEASED", escrows.findByPoolId(p.id).orElseThrow().status);
        assertThrows(MarketException.class, () -> contracts.confirmDelivery(p.id));
    }

    @Test void cancellingContractedPoolRefundsDeposit() {
        Long b = buyer("500000");
        Pool p = contracted(b);
        contracts.cancel(p.id);
        assertEquals(PoolStatus.CANCELLED, reload(p).status);
        same("500000", buyers.findById(b).orElseThrow().balance);
        assertEquals("REFUNDED", escrows.findByPoolId(p.id).orElseThrow().status);
        assertThrows(MarketException.class, () -> contracts.cancel(p.id));
    }
}
