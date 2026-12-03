ifeq ($(OS),Windows_NT)
    # Absolute path: make on Windows may run recipes through cmd, which does not run ./x.bat.
    GRADLEW := "$(CURDIR)/gradlew.bat"
else
    GRADLEW := ./gradlew
endif

# Run from the installed distribution, not `gradlew run`: Gradle does not give
# the program a real terminal, which the game needs for raw key input.
RUN_CP := "build/install/nangor-blast/lib/*"

.PHONY: build run run-2p run-gui map-maker run-map spike test clean

# Bonus B03. Example: make map-maker MAP=config/maps/my-map.txt, then make run-map MAP=config/maps/my-map.txt
MAP ?= config/maps/custom.txt

build:
	$(GRADLEW) build

run:
	$(GRADLEW) installDist
	java -cp $(RUN_CP) nangorblast.app.Main

# Bonus B04: two-player co-op on one keyboard.
run-2p:
	$(GRADLEW) installDist
	java -cp $(RUN_CP) nangorblast.app.Main --players 2

run-gui:
	$(GRADLEW) runGui

map-maker:
	$(GRADLEW) installDist
	java -cp $(RUN_CP) nangorblast.app.Main --map-maker $(MAP)

run-map:
	$(GRADLEW) installDist
	java -cp $(RUN_CP) nangorblast.app.Main --map $(MAP)

# S-02 terminal spike: key echo and 20 FPS redraw. Every member runs it once.
spike:
	$(GRADLEW) installDist
	java -cp $(RUN_CP) nangorblast.view.cli.TerminalSpike

test:
	$(GRADLEW) test

clean:
	$(GRADLEW) clean
