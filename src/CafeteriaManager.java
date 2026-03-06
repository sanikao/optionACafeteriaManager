import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Scanner;

//Cafeteria queue simulation - people arrive, wait and get served
//VIPs go to the front, regular people join the back
public class CafeteriaManager {

    //the queue itself, front = next person to serve
    private final ArrayDeque<String> line = new ArrayDeque<>();

    //stores arrival time for each person by name
    //also used to block duplicate arrivals - names stay here even after serving
    private final HashMap<String, Integer> arrivalTime = new HashMap<>();

    private int currentTime = 0;   //clock in minutes, moves with TICK
    private long totalWait = 0;    //total wait time across all served people
    private int servedCount = 0;   //how many people got served

    private int maxLineSize = 0;   //stretch - biggest line size recorded

    private static final int SERVICE_TIME = 2; //assumed minutes per person, used in ESTIMATE


    //prints all available commands
    public void help() {
        System.out.println("""
                Cafeteria line manager commands:
                  HELP                - show this message
                  ARRIVE <n>          - join the back of the line
                  VIP_ARRIVE <n>      - jump to the front of the line
                  SERVE               - serve the next person in line
                  LEAVE <n>           - remove someone from the line
                  PEEK                - see who's next without serving
                  SIZE                - how many people are in line
                  PRINT               - print the full line front->back
                  TICK <minutes>      - advance the clock by N minutes
                  STATS               - show served count & avg wait
                  ESTIMATE <n>        - estimate wait time for someone in line
                  EXIT                - quit the program""");
    }

    //adds person to the back of the line - O(1)
    public void arrive(String name) {
        if (!isValidName(name)) return;

        //checking map instead of line.contains() bc its O(1) and catches served people too
        if (arrivalTime.containsKey(name)) {
            System.out.println("Error: \"" + name + "\" is already in the system.");
            return;
        }

        line.addLast(name);
        arrivalTime.put(name, currentTime);
        updateMaxSize();
        System.out.println(name + " arrived at time " + currentTime + ". Line size = " + line.size());
    }

    //VIP goes straight to the front - addFirst() is O(1)
    public void vipArrive(String name) {
        if (!isValidName(name)) return;

        if (arrivalTime.containsKey(name)) {
            System.out.println("Error: \"" + name + "\" is already in the system.");
            return;
        }

        line.addFirst(name);
        arrivalTime.put(name, currentTime);
        updateMaxSize();
        System.out.println("VIP " + name + " arrived at time " + currentTime + " (front). Line size = " + line.size());
    }

    //serves next person, calculates how long they waited - O(1)
    public void serve() {
        if (line.isEmpty()) {
            System.out.println("No one to serve.");
            return;
        }

        String name = line.removeFirst();
        int waited = currentTime - arrivalTime.get(name);

        totalWait += waited;
        servedCount++;

        //NOT removing from map on purpose - prevents same name arriving again later
        System.out.println("Served: " + name + " (waited " + waited + " min).");
    }

    //person leaves voluntarily - removeFirstOccurrence is O(n) since it scans the whole deque
    public void leave(String name) {
        if (!isValidName(name)) return;

        boolean wasInLine = line.removeFirstOccurrence(name);

        if (wasInLine) {
            arrivalTime.remove(name); // remove from map so they can come back later
            System.out.println(name + " left the line voluntarily. Line size = " + line.size());
        } else {
            // either never arrived or already served
            System.out.println("Not found: \"" + name + "\" is not currently in line.");
        }
    }

    //shows next person without removing them - O(1)
    public void peek() {
        if (line.isEmpty()) {
            System.out.println("Line is empty.");
        } else {
            System.out.println("Next: " + line.peekFirst());
        }
    }

    public void size() {
        System.out.println("Size: " + line.size());
    }

    //prints everyone front to back
    public void print() {
        if (line.isEmpty()) {
            System.out.println("Line (front -> back): []");
            return;
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (String name : line) {
            if (!first) sb.append(", ");
            sb.append(name);
            first = false;
        }
        sb.append("]");
        System.out.println("Line (front -> back): " + sb);
    }

    //moves the clock forward, only accepts integers >= 0
    public void tick(String minutesStr) {
        int minutes;
        try {
            minutes = Integer.parseInt(minutesStr);
        } catch (NumberFormatException e) {
            System.out.println("Error: TICK requires an integer, got: \"" + minutesStr + "\"");
            return;
        }

        if (minutes < 0) {
            System.out.println("Error: TICK requires a non-negative number (got " + minutes + ").");
            return;
        }

        currentTime += minutes;
        System.out.println("Time advanced by " + minutes + " minutes. Current time = " + currentTime);
    }

    //shows served count and avg wait, avg is 0 if nobody served yet (avoids divide by zero)
    public void stats() {
        double avg = (servedCount == 0) ? 0.0 : (double) totalWait / servedCount;
        System.out.printf("Served count = %d, Avg wait = %.2f min.%n", servedCount, avg);
        System.out.println("Max line size ever = " + maxLineSize);
    }

    //STRETCH - estimates wait time based on position in line, O(n) to find position
    public void estimate(String name) {
        if (!isValidName(name)) return;

        int position = 0;
        boolean found = false;

        for (String person : line) {
            position++;
            if (person.equals(name)) {
                found = true;
                break;
            }
        }

        if (!found) {
            System.out.println("\"" + name + "\" is not currently in line.");
            return;
        }

        int estimatedWait = position * SERVICE_TIME;
        System.out.println("Estimated wait for " + name + ": ~" + estimatedWait +
                " min (position " + position + " x " + SERVICE_TIME + " min/person).");
    }


    //name cant be empty or have spaces
    private boolean isValidName(String name) {
        if (name == null || name.isEmpty()) {
            System.out.println("Error: name cannot be empty.");
            return false;
        }
        if (name.contains(" ")) {
            System.out.println("Error: name cannot contain spaces (got: \"" + name + "\").");
            return false;
        }
        return true;
    }

    // updates max size tracker after every arrival
    private void updateMaxSize() {
        if (line.size() > maxLineSize) {
            maxLineSize = line.size();
        }
    }


    public static void main(String[] args) {
        CafeteriaManager manager = new CafeteriaManager();
        Scanner scanner = new Scanner(System.in);

        manager.help();
        System.out.println();

        while (scanner.hasNextLine()) {
            String raw = scanner.nextLine().trim();

            if (raw.isEmpty()) continue;

            // split into command + argument, limit 2 so names with spaces fail validation later
            String[] parts = raw.split("\\s+", 2);
            String cmd = parts[0].toUpperCase(); // commands are case insensitive
            String arg = (parts.length > 1) ? parts[1] : "";

            System.out.print("> ");

            switch (cmd) {
                case "HELP"       -> manager.help();
                case "ARRIVE"     -> {
                    if (arg.isEmpty()) System.out.println("Usage: ARRIVE <n>");
                    else manager.arrive(arg);
                }
                case "VIP_ARRIVE" -> {
                    if (arg.isEmpty()) System.out.println("Usage: VIP_ARRIVE <n>");
                    else manager.vipArrive(arg);
                }
                case "SERVE"      -> manager.serve();
                case "LEAVE"      -> {
                    if (arg.isEmpty()) System.out.println("Usage: LEAVE <n>");
                    else manager.leave(arg);
                }
                case "PEEK"       -> manager.peek();
                case "SIZE"       -> manager.size();
                case "PRINT"      -> manager.print();
                case "TICK"       -> {
                    if (arg.isEmpty()) System.out.println("Usage: TICK <minutes>");
                    else manager.tick(arg);
                }
                case "STATS"      -> manager.stats();
                case "ESTIMATE"   -> {
                    if (arg.isEmpty()) System.out.println("Usage: ESTIMATE <n>");
                    else manager.estimate(arg);
                }
                case "EXIT"       -> {
                    System.out.println("Goodbyeee");
                    scanner.close();
                    return;
                }
                default -> System.out.println("Unknown command: \"" + cmd + "\". type HELP for a list.");
            }
        }

        // end of input, exit cleanly
        System.out.println("Goodbyeee");
        scanner.close();
    }
}