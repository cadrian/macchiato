## Build and Run

### Build

```bash
# Build entire project
mvn clean install

# Build only Macchiato-gui
mvn -pl Macchiato-gui clean compile

# Run
mvn -pl Macchiato-gui exec:java -Dexec.mainClass="net.cadrian.macchiatogui.MacchiatoGui"
```

### Run Scripts

```bash
./gui.sh        # Linux/Mac script to run
./compile.sh    # Compile script
./pkg.sh        # Package script
```

---

