.PHONY: db run test demo clean
db:    ; docker compose up -d db
run:   ; ./run.sh
test: db ; mvn -B test
demo:  ; scripts/demo.sh
clean: ; mvn -B clean; docker compose down
