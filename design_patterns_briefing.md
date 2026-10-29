# Design Patterns Briefing & Java Code Implementations

## 1. Creational Patterns
Creational patterns address how objects are instantiated and created.

### Builder Pattern
- **Purpose:** Constructs complex objects step by step, separating the construction process from the final object representation.
- **Use Cases:** When an object requires many optional properties or parameters during instantiation, or when different configurations of the same object are needed using the same building process.
- **Java Code Example:**
```java
class Computer {
    private String cpu;
    private int ram;
    private int storage;
    private String gpu;

    private Computer(Builder builder) {
        this.cpu = builder.cpu;
        this.ram = builder.ram;
        this.storage = builder.storage;
        this.gpu = builder.gpu;
    }

    public static class Builder {
        private String cpu;
        private int ram;
        private int storage;
        private String gpu;

        public Builder(String cpu) {
            this.cpu = cpu;
        }

        public Builder setRam(int ram) {
            this.ram = ram;
            return this;
        }

        public Builder setStorage(int storage) {
            this.storage = storage;
            return this;
        }

        public Builder setGpu(String gpu) {
            this.gpu = gpu;
            return this;
        }

        public Computer build() {
            if (this.cpu == null) {
                System.out.println("CPU must be specified!");
            }
            return new Computer(this);
        }
    }

    @Override
    public String toString() {
        return "CPU: " + this.cpu + "\nRAM: " + this.ram + " GB\nStorage: " + this.storage + " GB\nGPU: " + this.gpu;
    }
}

public class Test {
    public static void main(String[] args) {
        Computer computer = new Computer.Builder("Intel Core i7")
                .setRam(16)
                .setStorage(512)
                .setGpu("Nvidia RTX 5070")
                .build();
        System.out.println(computer);
    }
}
```

### Prototype Pattern
- **Purpose:** Creates new objects by cloning an existing prototype object rather than instantiating classes from scratch.
- **Use Cases:** When creating a new object from scratch is resource-intensive or overly complex, or when creating a new object that shares most properties with an existing prototype.
- **Java Code Example:**
```java
interface Prototype {
    public Prototype clone();
}

class Zombie implements Prototype {
    private String type;
    private int attackPower;
    private int health;

    public Zombie(String type, int attackPower, int health) {

    
        this.type = type;
        this.attackPower = attackPower;
        this.health = health;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setAttackPower(int attackPower) {
        this.attackPower = attackPower;
    }

    public void setHealth(int health) {
        this.health = health;
    }

    public void display() {
        System.out.println("Type: " + this.type);
        System.out.println("Attack Power: " + this.attackPower);
        System.out.println("Health: " + this.health);
    }

    @Override
    public Zombie clone() {
        return new Zombie(this.type, this.attackPower, this.health);
    }
}

public class Test {
    public static void main(String[] args) {
        Zombie z1 = new Zombie("Ice Zombie", 50, 100);
        Zombie z2 = z1.clone();
        z2.setType("Fire Zombie");
        z2.setAttackPower(80);
        z1.display();
        z2.display();
    }
}
```

---

## 2. Structural Patterns
Structural patterns govern how classes and objects are assembled into larger, flexible structures.

### Decorator Pattern
- **Purpose:** Dynamically attaches additional responsibilities or behaviors to an object at runtime by wrapping it inside compatible wrapper objects.
- **Use Cases:** When optional behaviors must be combined flexibly without causing a subclass explosion.
- **Java Code Example:**
```java
interface IceCream {
    public String getDescription();
    public double getPrice();
}

class VanillaIceCream implements IceCream {
    @Override
    public String getDescription() {
        return "Vanilla Ice Cream";
    }

    @Override
    public double getPrice() {
        return 100;
    }
}

abstract class IceCreamDecorator implements IceCream {
    protected IceCream iceCream;

    public IceCreamDecorator(IceCream iceCream) {
        this.iceCream = iceCream;
    }
}

class ChocolateTopping extends IceCreamDecorator {
    public ChocolateTopping(IceCream iceCream) {
        super(iceCream);
    }

    @Override
    public String getDescription() {
        return this.iceCream.getDescription() + " with Chocolate Topping";
    }

    @Override
    public double getPrice() {
        return this.iceCream.getPrice() + 50;
    }
}

class NutsTopping extends IceCreamDecorator {
    public NutsTopping(IceCream iceCream) {
        super(iceCream);
    }

    @Override
    public String getDescription() {
        return this.iceCream.getDescription() + " with Nuts Topping";
    }

    @Override
    public double getPrice() {
        return this.iceCream.getPrice() + 25;
    }
}

public class Test {
    public static void main(String[] args) {
        IceCream iceCream1 = new VanillaIceCream();
        System.out.println(iceCream1.getDescription());
        System.out.println(iceCream1.getPrice());
        IceCream iceCream2 = new VanillaIceCream();
        iceCream2 = new ChocolateTopping(iceCream2);
        System.out.println(iceCream2.getDescription());
        System.out.println(iceCream2.getPrice());
        iceCream2 = new NutsTopping(iceCream2);
        System.out.println(iceCream2.getDescription());
        System.out.println(iceCream2.getPrice());
    }
}
```

### Composite Pattern
- **Purpose:** Composes objects into tree structures to represent part-whole hierarchies, allowing individual objects and compositions to be treated uniformly.
- **Use Cases:** When organizing objects into tree-like hierarchies (such as file systems or organizational structures) where leaves and containers share a component interface.
- **Java Code Example:**
```java
import java.util.ArrayList;

interface Component {
    public void display();
    public double getSize();
}

class File implements Component {
    private String name;
    private double size;

    public File(String name, double size) {
        this.name = name;
        this.size = size;
    }

    @Override
    public void display() {
        System.out.println("File: " + this.name + ", Size: " + this.getSize() + " Mb");
    }

    @Override
    public double getSize() {
        return this.size;
    }
}

class Folder implements Component {
    private String name;
    private ArrayList<Component> componentArrayList = new ArrayList<>();

    public Folder(String name) {
        this.name = name;
    }

    public void add(Component component) {
        componentArrayList.add(component);
    }

    public void remove(Component component) {
        componentArrayList.remove(component);
    }

    @Override
    public void display() {
        System.out.println("Folder: " + this.name + ", Total Size: " + getSize() + " Mb");
        for (Component component : componentArrayList) {
            component.display();
        }
    }

    @Override
    public double getSize() {
        double total = 0;
        for (Component component : componentArrayList) {
            total += component.getSize();
        }
        return total;
    }
}

public class Test {
    public static void main(String[] args) {
        Folder folder1 = new Folder("Desktop");
        Folder folder2 = new Folder("Documents");
        File file1 = new File("Game.exe", 2048);
        folder1.add(file1);
        Folder folder3 = new Folder("Images");
        folder1.add(folder2);
        folder1.add(folder3);
        File file2 = new File("Note.txt", 1.5);
        folder2.add(file2);
        File file3 = new File("Report.pdf", 4);
        folder2.add(file3);
        File file4 = new File("Photo.jpg", 8.2);
        folder3.add(file4);
        folder1.display();
    }
}
```

### Bridge Pattern
- **Purpose:** Decouples an abstraction from its implementation so that both can vary independently.
- **Use Cases:** When a feature must work across multiple distinct platform implementations without creating a multiplication of subclasses.
- **Java Code Example:**
```java
interface OS {
    public void launchApp();
    public void closeApp();
}

class Windows implements OS {
    @Override
    public void launchApp() {
        System.out.println("Windows: App Launching");
    }

    @Override
    public void closeApp() {
        System.out.println("Windows: App Closing");
    }
}

class macOS implements OS {
    @Override
    public void launchApp() {
        System.out.println("macOS: App Launching");
    }

    @Override
    public void closeApp() {
        System.out.println("macOS: App Closing");
    }
}

abstract class App {
    protected OS os;

    public App(OS os) {
        this.os = os;
    }

    public abstract void run();
    public abstract void exit();
}

class TextEditor extends App {
    public TextEditor(OS os) {
        super(os);
    }

    @Override
    public void run() {
        System.out.println("Text Editor Running...");
        os.launchApp();
    }

    @Override
    public void exit() {
        System.out.println("Text Editor Closing...");
        os.closeApp();
    }
}

class MediaPlayer extends App {
    public MediaPlayer(OS os) {
        super(os);
    }

    @Override
    public void run() {
        System.out.println("Media Player Running...");
        os.launchApp();
    }

    @Override
    public void exit() {
        System.out.println("Media Player Closing...");
        os.closeApp();
    }
}

public class Test {
    public static void main(String[] args) {
        OS os1 = new Windows();
        OS os2 = new macOS();
        App app1 = new TextEditor(os1);
        app1.run();
        app1.exit();
        App app2 = new TextEditor(os2);
        app2.run();
        app2.exit();
    }
}
```

### Flyweight Pattern
- **Purpose:** Reduces memory usage by sharing common immutable data (intrinsic state) across many similar objects instead of duplicating data in every instance.
- **Use Cases:** When a system manages a large quantity of similar objects with shared intrinsic state.
- **Java Code Example:**
```java
import java.util.HashMap;
import java.util.Map;

class SharedZombie {
    private String type;
    private int attackPower;
    private String texture;

    public SharedZombie(String type, int attackPower, String texture) {
        this.type = type;
        this.attackPower = attackPower;
        this.texture = texture;
    }

    public String getType() {
        return type;
    }

    public int getAttackPower() {
        return attackPower;
    }

    public String getTexture() {
        return texture;
    }
}

class SharedZombiePool {
    private static Map<String, SharedZombie> zombieMap = new HashMap<>();

    public static SharedZombie getZombie(String type, int attackPower, String texture) {
        if (zombieMap.containsKey(type)) {
            return zombieMap.get(type);
        } else {
            SharedZombie sharedZombie = new SharedZombie(type, attackPower, texture);
            zombieMap.put(type, sharedZombie);
            return sharedZombie;
        }
    }
}

class Zombie {
    private int x;
    private int y;
    private int health;
    private SharedZombie sharedZombie;

    public Zombie(String type, int attackPower, String texture, int x, int y, int health) {
        this.x = x;
        this.y = y;
        this.health = health;
        this.sharedZombie = SharedZombiePool.getZombie(type, attackPower, texture);
    }

    public void display() {
        System.out.println("Type: " + this.sharedZombie.getType());
        System.out.println("Attack Power: " + this.sharedZombie.getAttackPower());
        System.out.println("Texture: " + this.sharedZombie.getTexture());
        System.out.println("Position: x = " + this.x + ", y = " + this.y);
        System.out.println("Health: " + this.health);
        System.out.println();
    }
}

public class Test {
    public static void main(String[] args) {
        Zombie z1 = new Zombie("Ice", 10, "Blue", 250, 250, 100);
        Zombie z2 = new Zombie("Fire", 25, "Red", 500, 250, 100);
        Zombie z3 = new Zombie("Ice", 10, "Blue", 500, 250, 90);
        Zombie z4 = new Zombie("Ice", 10, "Blue", 750, 250, 100);
        z1.display();
        z2.display();
        z3.display();
        z4.display();
    }
}
```

---

## 3. Behavioral Patterns
Behavioral patterns focus on algorithms, responsibility assignment, and communication between objects.

### Chain of Responsibility Pattern
- **Purpose:** Passes a request along a sequential chain of potential handler objects where each handler decides whether to process the request or delegate it to the next handler.
- **Use Cases:** When multiple objects can handle a request without sender-receiver coupling.
- **Java Code Example:**
```java
class Patient {
    private String name;
    private String symptom;

    public Patient(String name, String symptom) {
        this.name = name;
        this.symptom = symptom;
    }

    public String getName() {
        return name;
    }

    public String getSymptom() {
        return symptom;
    }
}

abstract class Doctor {
    private Doctor doctor;

    public Doctor getDoctor() {
        return doctor;
    }

    public void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public abstract void handle(Patient patient);
}

class GeneralDoctor extends Doctor {
    @Override
    public void handle(Patient patient) {
        if (patient.getSymptom().equalsIgnoreCase("Fever")) {
            System.out.println("General Doctor is treating " + patient.getName());
        } else if (this.getDoctor() != null) {
            this.getDoctor().handle(patient);
        }
    }
}

class Specialist extends Doctor {
    @Override
    public void handle(Patient patient) {
        if (patient.getSymptom().equalsIgnoreCase("Chest Pain")) {
            System.out.println("Specialist is treating " + patient.getName());
        } else if (this.getDoctor() != null) {
            this.getDoctor().handle(patient);
        }
    }
}

class Consultant extends Doctor {
    @Override
    public void handle(Patient patient) {
        if (patient.getSymptom().equalsIgnoreCase("Heart Problem")) {
            System.out.println("Consultant is treating " + patient.getName());
        } else {
            System.out.println("Can't Handle..");
        }
    }
}

public class Test {
    public static void main(String[] args) {
        Patient patient = new Patient("Saman", "Heart Problem");
        GeneralDoctor generalDoctor = new GeneralDoctor();
        Specialist specialist = new Specialist();
        Consultant consultant = new Consultant();
        generalDoctor.setDoctor(specialist);
        specialist.setDoctor(consultant);
        generalDoctor.handle(patient);
    }
}
```

### Interpreter Pattern
- **Purpose:** Represents a language's grammar using objects and provides an interpreter to evaluate expressions written in that language.
- **Use Cases:** Evaluating expressions following a defined grammar tree (such as mathematical expression evaluation).
- **Java Code Example:**
```java
interface Expression {
    public int interpret();
}

class TerminalExpression implements Expression {
    private int value;

    public TerminalExpression(int value) {
        this.value = value;
    }

    @Override
    public int interpret() {
        return this.value;
    }
}

class NonTerminalExpression implements Expression {
    private Expression e1;
    private Expression e2;

    public NonTerminalExpression(Expression e1, Expression e2) {
        this.e1 = e1;
        this.e2 = e2;
    }

    @Override
    public int interpret() {
        return e1.interpret() + e2.interpret();
    }
}

public class Test {
    public static void main(String[] args) {
        Expression e1 = new NonTerminalExpression(
                new TerminalExpression(10),
                new TerminalExpression(20)
        );
        Expression e2 = new NonTerminalExpression(
                new NonTerminalExpression(
                        new TerminalExpression(10),
                        new TerminalExpression(20)
                ),
                new TerminalExpression(50)
        );
        System.out.println(e1.interpret());
        System.out.println(e2.interpret());
    }
}
```

### Mediator Pattern
- **Purpose:** Centralizes complex communications and interactions between multiple objects inside a dedicated mediator object, preventing direct couplings between components.
- **Use Cases:** Coordinating communication across multiple interconnected components (e.g., an airport control tower managing flight arrivals and departures).
- **Java Code Example:**
```java
interface AirTrafficControl {
    public void requestTakeoff(Flight f);
    public void requestLanding(Flight f);
    public void notifyFlight(String message, Flight f);
}

class AirportControlTower implements AirTrafficControl {
    @Override
    public void requestTakeoff(Flight f) {
        System.out.println("Flight: " + f.getNumber() + " request permission to take-off");
        notifyFlight("Take-off approved", f);
    }

    @Override
    public void requestLanding(Flight f) {
        System.out.println("Flight: " + f.getNumber() + " request permission to landing");
        notifyFlight("Landing approved", f);
    }

    @Override
    public void notifyFlight(String message, Flight f) {
        f.receiveMessage(message);
    }
}

abstract class Flight {
    private AirTrafficControl airTrafficControl;
    private String number;

    public Flight(AirTrafficControl airTrafficControl, String number) {
        this.airTrafficControl = airTrafficControl;
        this.number = number;
    }

    public String getNumber() {
        return number;
    }

    public void requestTakeoff() {
        airTrafficControl.requestTakeoff(this);
    }

    public void requestLanding() {
        airTrafficControl.requestLanding(this);
    }

    public abstract void receiveMessage(String message);
}

class FlightA extends Flight {
    public FlightA(AirTrafficControl airTrafficControl, String number) {
        super(airTrafficControl, number);
    }

    @Override
    public void receiveMessage(String message) {
        System.out.println("Flight A: " + getNumber() + " New Message: " + message);
    }
}

class FlightB extends Flight {
    public FlightB(AirTrafficControl airTrafficControl, String number) {
        super(airTrafficControl, number);
    }

    @Override
    public void receiveMessage(String message) {
        System.out.println("Flight B: " + getNumber() + " New Message: " + message);
    }
}

public class Test {
    public static void main(String[] args) {
        AirportControlTower airportControlTower = new AirportControlTower();
        Flight f1 = new FlightA(airportControlTower, "123");
        Flight fb2 = new FlightB(airportControlTower, "456");
        f1.requestLanding();
        fb2.requestLanding();
        f1.requestTakeoff();
    }
}
```

### Memento Pattern
- **Purpose:** Captures and stores an object's internal state snapshot so that it can be restored later without breaking encapsulation.
- **Use Cases:** Saving game checkpoints, player scores, or supporting undo/redo mechanisms.
- **Java Code Example:**
```java
import java.util.Stack;

class Player {
    private String name;
    private int health;
    private int score;

    public Player(String name, int health, int score) {
        this.name = name;
        this.health = health;
        this.score = score;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        this.health = health;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public void display() {
        System.out.println("Player Name: " + this.name);
        System.out.println("Health: " + this.health);
        System.out.println("Score: " + this.score);
    }
}

final class PlayerMemento {
    private int score;

    public PlayerMemento(int score) {
        this.score = score;
    }

    public int getScore() {
        return score;
    }
}

class GameCaretaker {
    private Stack<PlayerMemento> playerMementoStack = new Stack<>();

    public void saveGame(Player player) {
        PlayerMemento playerMemento = new PlayerMemento(player.getScore());
        playerMementoStack.push(playerMemento);
        System.out.println("Game Saved Successfully!");
    }

    public void loadGame(Player player) {
        PlayerMemento playerMemento = playerMementoStack.pop();
        player.setScore(playerMemento.getScore());
        System.out.println("Game Loaded Successfully!");
    }
}

public class Test {
    public static void main(String[] args) {
        Player player = new Player("Mike", 100, 500);
        GameCaretaker gameCaretaker = new GameCaretaker();
        gameCaretaker.saveGame(player);
        player.setScore(300);
        gameCaretaker.saveGame(player);
        player.setScore(250);
        gameCaretaker.saveGame(player);
        player.setScore(600);
        player.display();
        gameCaretaker.loadGame(player);
        player.display();
        gameCaretaker.loadGame(player);
        player.display();
    }
}
```

### Visitor Pattern
- **Purpose:** Separates an algorithm from an object structure on which it operates, allowing new operations to be added without modifying existing classes.
- **Use Cases:** Executing operations (like feeding animals or calculating shopping cart totals) across a varied collection of elements.
- **Java Code Example:**
```java
interface Visitor {
    public void visit(Lion lion);
    public void visit(Elephant elephant);
    public void visit(Dog dog);
}

interface Animal {
    public void run();
    public void accept(Visitor visitor);
}

class EatVisitor implements Visitor {
    @Override
    public void visit(Lion lion) {
        System.out.println("Lion-Eat");
    }

    @Override
    public void visit(Elephant elephant) {
        System.out.println("Elephant-Eat");
    }

    @Override
    public void visit(Dog dog) {
        System.out.println("Dog-Eat");
    }
}

class Lion implements Animal {
    @Override
    public void run() {
        System.out.println("Lion-Run");
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}

class Elephant implements Animal {
    @Override
    public void run() {
        System.out.println("Elephant-Run");
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}

class Dog implements Animal {
    @Override
    public void run() {
        System.out.println("Dog-Run");
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
    }
}

public class Test {
    public static void main(String[] args) {
        Lion lion = new Lion();
        Elephant elephant = new Elephant();
        Dog dog = new Dog();
        lion.run();
        elephant.run();
        dog.run();
        EatVisitor eatVisitor = new EatVisitor();
        lion.accept(eatVisitor);
        elephant.accept(eatVisitor);
        dog.accept(eatVisitor);
    }
}
```

---

## 4. Compound Patterns
Model-View-Controller (MVC): Combines multiple patterns (Observer, Strategy, Composite, Factory Method, Command, Mediator) to separate application responsibilities into Model (POJOs/Data), View (JSP/HTML), and Controller (Servlets).

---

## 5. Common Anti-Patterns

### Anti-Pattern 1: Spaghetti Code
- **What it is:** Code with tangled control flow and poorly organized logic that makes it difficult to understand and safely modify.

### Anti-Pattern 2: God Object
- **What it is:** A class that knows too much or does too much. It takes on many responsibilities that would be better distributed among appropriately designed classes.

### Anti-Pattern 3: Copy-Paste Programming
- **What it is:** Occurs when developers duplicate existing code instead of reusing or appropriately extracting shared logic.

### Anti-Pattern 4: Long Method
- **What it is:** A method that contains so many steps, decisions, or responsibilities that it becomes difficult to understand, test, reuse, and maintain.

### Anti-Pattern 5: Tight Coupling
- **What it is:** One class depends too directly on another concrete class, making changes and testing difficult.

### Anti-Pattern 6: Primitive Obsession
- **What it is:** A design relies excessively on primitive types such as `int`, `double`, and `String` to represent meaningful domain concepts.

### Anti-Pattern 7: Magic Numbers and Strings
- **What it is:** Values appear directly in the code without clear names or explanations of their meaning.

### Anti-Pattern 8: Swallowed Exceptions
- **What it is:** A program catches an exception but ignores it, making failures difficult to detect and diagnose.