package am.cropmarket.api;

import am.cropmarket.domain.*;
import am.cropmarket.repo.*;
import am.cropmarket.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class MarketController {

    public record NewSupplier(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 80) String region) {}
    public record NewBuyer(@NotBlank @Size(max = 120) String name, @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal balance) {}
    public record TopUp(@NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount) {}
    public record NewPool(@NotNull Long buyerId, @NotNull Long commodityId,
                          @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal targetKg,
                          @NotNull LocalDate harvestDate, @NotNull LocalDate deliveryDate) {}
    public record Join(@NotNull Long supplierId,
                       @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal quantityKg) {}
    public record PoolDetails(Pool pool, List<Contribution> contributions, List<PriceHistory> priceHistory,
                              Escrow escrow, List<ClearingCommand> clearingCommands, List<Notification> notifications) {}

    private final VerificationService verification;
    private final PoolService poolService;
    private final ContractService contractService;
    private final PoolRepository pools;
    private final SupplierRepository suppliers;
    private final BuyerRepository buyers;
    private final CommodityRepository commodities;
    private final CategoryRepository categories;
    private final ContributionRepository contributions;
    private final PriceHistoryRepository history;
    private final EscrowRepository escrows;
    private final ClearingCommandRepository commands;
    private final NotificationRepository notifications;

    public MarketController(PoolService poolService, ContractService contractService, PoolRepository pools,
                            SupplierRepository suppliers, BuyerRepository buyers, CommodityRepository commodities,
                            CategoryRepository categories, ContributionRepository contributions,
                            PriceHistoryRepository history, EscrowRepository escrows,
                            ClearingCommandRepository commands, NotificationRepository notifications,
                            VerificationService verification) {
        this.verification = verification;
        this.poolService = poolService;
        this.contractService = contractService;
        this.pools = pools;
        this.suppliers = suppliers;
        this.buyers = buyers;
        this.commodities = commodities;
        this.categories = categories;
        this.contributions = contributions;
        this.history = history;
        this.escrows = escrows;
        this.commands = commands;
        this.notifications = notifications;
    }

    @GetMapping("/categories") public List<Category> categories() { return categories.findAll(); }
    @GetMapping("/commodities") public List<Commodity> commodities() { return commodities.findAll(); }
    @GetMapping("/suppliers") public List<Supplier> suppliers() { return suppliers.findAll(); }
    @GetMapping("/buyers") public List<Buyer> buyers() { return buyers.findAll(); }
    @GetMapping("/pools") public List<Pool> pools() { return pools.findAll(); }

    @PostMapping("/suppliers") @ResponseStatus(HttpStatus.CREATED)
    public Supplier addSupplier(@Valid @RequestBody NewSupplier body) {
        Supplier s = new Supplier();
        s.name = body.name();
        s.region = body.region();
        return suppliers.save(s);
    }

    @PostMapping("/buyers") @ResponseStatus(HttpStatus.CREATED)
    public Buyer addBuyer(@Valid @RequestBody NewBuyer body) {
        Buyer b = new Buyer();
        b.name = body.name();
        b.balance = body.balance();
        return buyers.save(b);
    }

    @PostMapping("/buyers/{id}/top-up")
    public Buyer topUp(@PathVariable Long id, @Valid @RequestBody TopUp body) {
        return contractService.topUp(id, body.amount());
    }

    @PostMapping("/pools") @ResponseStatus(HttpStatus.CREATED)
    public Pool open(@Valid @RequestBody NewPool b) {
        return poolService.open(b.buyerId(), b.commodityId(), b.targetKg(), b.harvestDate(), b.deliveryDate());
    }

    @PostMapping("/pools/{id}/contributions") @ResponseStatus(HttpStatus.CREATED)
    public Pool join(@PathVariable Long id, @Valid @RequestBody Join body) {
        return poolService.join(id, body.supplierId(), body.quantityKg());
    }

    @PostMapping("/pools/{id}/delivery")
    public Pool delivery(@PathVariable Long id) { return contractService.confirmDelivery(id); }

    @PostMapping("/pools/{id}/cancel")
    public Pool cancel(@PathVariable Long id) { return contractService.cancel(id); }

    @GetMapping("/pools/{id}/verification")
    public VerificationService.Result verify(@PathVariable Long id) { return verification.verify(id); }

    @GetMapping("/pools/{id}")
    public PoolDetails pool(@PathVariable Long id) {
        Pool pool = pools.findById(id)
                .orElseThrow(() -> new MarketException(HttpStatus.NOT_FOUND, "Pool " + id + " not found"));
        List<Contribution> parts = contributions.findByPoolIdOrderById(id);
        return new PoolDetails(pool, parts, history.findByPoolIdOrderById(id), escrows.findByPoolId(id).orElse(null),
                commands.findByContributionIdIn(parts.stream().map(c -> c.id).toList()),
                notifications.findByPoolIdOrderById(id));
    }
}
