# 3-minute live demonstration plan
1. (0:00) One sentence: farmers pool harvests, price falls with volume, contract executes automatically and is verifiable.
2. (0:20) Open the console at http://localhost:8080/ : open a tomato pool (target 1000 kg). Price 400.
3. (0:50) Join 600 kg -> price 380. Join 400 kg -> price 360, status TARGET_REACHED.
4. (1:30) Refresh after two seconds: CONTRACTED, contract number, deposit, integrity line "intact".
5. (2:00) Show the Reason column: each price has an explanation.
6. (2:15) Tamper: run the update from scripts/demo.sh output, refresh: integrity line reports a broken entry.
7. (2:45) Close: limits (no authentication, simulated payments) and next steps.
Fallback if the live system fails: run `scripts/demo.sh` or show the report's evidence figures.
