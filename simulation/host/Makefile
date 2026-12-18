# Builds the virtual glove: the real sketch on a simulated Nano.  make && ./virtual_nano --help
CXX ?= g++
CXXFLAGS ?= -std=c++17 -O2 -Wall -Wextra -Wno-unused-parameter
SKETCH := ../../firmware/talkglove_telemetry.ino

virtual_nano: virtual_nano.cpp arduino/*.h $(SKETCH)
	$(CXX) $(CXXFLAGS) -Iarduino '-DTG1_SKETCH="$(SKETCH)"' -o $@ virtual_nano.cpp -lm

clean:
	rm -f virtual_nano virtual_nano.exe

# Firmware streams the app's FirmwareSamplesTest checks. Rerun after any firmware change.
samples: virtual_nano
	mkdir -p samples
	for n in 1 2 3; do ./virtual_nano --seed $$n --reps 3 --labels samples/wearer$$n.labels.csv > samples/wearer$$n.tg1 || exit 1; done

.PHONY: clean samples
