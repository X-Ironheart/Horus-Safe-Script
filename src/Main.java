import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

// واجهة البرنامج اللى المستخدم بيتعامل معاها
public class Main {

    private static final Scanner INPUT = new Scanner(System.in);

    public static void main(String[] args) {
        Hospitaldata.load_drugs_file();
        Hospitaldata.load_patientlogs_file();
        printBanner();

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Choose an option: ", 1, 4);
            switch (choice) {
                case 1:
                    newPatient();
                    break;
                case 2:
                    returningPatient();
                    break;
                case 3:
                    adminPortal();
                    break;
                case 4:
                    running = false;
                    System.out.println("\nGoodbye. Stay safe.");
                    break;
                default:
                    break;
            }
        }

        INPUT.close();
    }

    // القوائم

    private static void printBanner() {
        System.out.println("=============================================");
        System.out.println("===              WELCOME TO              ===");
        System.out.println("==            HORUS-SAFE-SCRIPT           ==");
        System.out.println("=============================================");
        System.out.printf(Locale.ROOT, "==    loaded Drugs: %-3d   ==   patients: %-3d ==%n",
                Hospitaldata.drugs_count, Hospitaldata.patients_count);
        System.out.println("=============================================");
    }

    private static void printMainMenu() {
        System.out.println();
        System.out.println("--- MAIN MENU ---");
        System.out.println("1) New patient check-up");
        System.out.println("2) Returning patient");
        System.out.println("3) Admin dashboard");
        System.out.println("4) Exit");
    }

    private static void printAdminMenu() {
        System.out.println();
        System.out.println("--- ADMIN DASHBOARD ---");
        System.out.println("1) View all drugs");
        System.out.println("2) Add a new drug");
        System.out.println("3) Update a drug price");
        System.out.println("4) View patient visit logs");
        System.out.println("5) View one patient's history");
        System.out.println("6) Back to main menu");
    }

    // المريض

    private static void newPatient() {
        System.out.println();
        System.out.println("--- NEW PATIENT CHECK-UP ---");
        String name = readRequired("Patient name: ");
        collectAndConsult(name);
    }

    private static void returningPatient() {
        System.out.println();
        System.out.println("--- RETURNING PATIENT ---");
        String name = readRequired("Patient name: ");
        int index = MedicalLogic.findPatient(name);

        if (index == -1) {
            System.out.println("No previous visit found for \"" + name + "\". Starting a new record.");
            collectAndConsult(name);
            return;
        }

        int age = MedicalLogic.getPatientAge(index);
        String gender = MedicalLogic.getPatientGender(index);
        String previousChronic = MedicalLogic.getPatientChronic(index);
        String previousDisease = MedicalLogic.getPatientDisease(index);
        String previousDrug = MedicalLogic.getPatientDrug(index);

        System.out.println();
        System.out.println("Welcome back, " + name + "!");
        System.out.println("Age / Gender : " + age + " / " + gender);
        System.out.println("Last disease : " + shorten(previousDisease, 70));
        System.out.println("Last chronic : " + shorten(displayConditions(previousChronic), 70));
        System.out.println("Last drug    : " + shorten(previousDrug, 70));
        System.out.printf(Locale.ROOT, "Last bill    : %.2f%n", MedicalLogic.getPatientBill(index));

        String disease = readDisease("Active disease / symptom today (e.g. Headache, Fever): ");

        String chronic;
        if (MedicalLogic.isNoCondition(previousChronic)) {
            chronic = readChronicConditions("");
        } else {
            String reuse = readLine("Use the same chronic conditions (" + previousChronic + ")? (y/n): ");
            chronic = isYes(reuse) ? previousChronic : readChronicConditions("");
        }

        runConsultation(name, age, gender, disease, chronic);
    }

    private static void collectAndConsult(String name) {
        int age = readInt("Age: ", 1, 120);
        String gender = readGender();
        String disease = readDisease("Active disease / symptom (e.g. Headache, Fever): ");
        String chronic = readChronicConditions("");
        runConsultation(name, age, gender, disease, chronic);
    }

    private static void runConsultation(String name, int age, String gender,
                                        String disease, String chronic) {
        MedicalLogic.PrescriptionResult result = MedicalLogic.analyze(disease, chronic);

        System.out.println();
        System.out.println("=============================================");
        System.out.println("          PRESCRIPTION SAFETY CHECK");
        System.out.println("=============================================");
        System.out.println("Patient : " + name + " (" + age + ", " + gender + ")");
        System.out.println("Disease : " + disease);
        System.out.println("Chronic : " + displayConditions(chronic));
        System.out.println("---------------------------------------------");

        if (!result.hasMatches()) {
            System.out.println("No medication in the database matches \"" + disease + "\".");
            System.out.println("Add the medication from the admin dashboard or refer the patient.");
            return;
        }

        if (!result.hasSafeDrugs()) {
            System.out.println("All " + result.matchedCount
                    + " matching medication(s) are contraindicated for this patient:");
            for (MedicalLogic.DrugCheck drug : result.blockedDrugs) {
                System.out.println("  [X] " + drug.name + " -> " + drug.warning);
            }
            System.out.println();
            System.out.println("REFER THE PATIENT TO A SPECIALIST IMMEDIATELY.");
            return;
        }

        System.out.println("SAFE MEDICATIONS:");
        for (int i = 0; i < result.safeDrugs.size(); i++) {
            MedicalLogic.DrugCheck drug = result.safeDrugs.get(i);
            System.out.printf(Locale.ROOT, "  %d) %-30s %10.2f%n",
                    i + 1, drug.name, drug.price);
        }

        if (!result.blockedDrugs.isEmpty()) {
            System.out.println();
            System.out.println("BLOCKED FOR SAFETY:");
            for (MedicalLogic.DrugCheck drug : result.blockedDrugs) {
                System.out.println("  [X] " + drug.name + " -> " + drug.warning);
            }
        }

        int[] selected = readDrugSelection(result);
        if (selected.length == 0) {
            System.out.println("No prescription issued.");
            return;
        }

        double bill = MedicalLogic.calculateBill(selected);
        System.out.println();
        System.out.println("Prescription : " + MedicalLogic.joinDrugNamesWithPrices(selected));
        System.out.printf(Locale.ROOT, "Total bill   : %.2f%n", bill);

        if (isYes(readLine("Save this visit to the patient log? (y/n): "))) {
            boolean saved = MedicalLogic.saveVisit(
                    name, age, gender, disease, chronic,
                    MedicalLogic.joinDrugNames(selected), bill
            );
            if (saved) {
                System.out.println("Visit saved to patients_log.csv.");
            } else {
                System.out.println("The visit could not be saved. Check the file permissions.");
            }
        }
    }

    private static int[] readDrugSelection(MedicalLogic.PrescriptionResult result) {
        while (true) {
            System.out.println();
            String line = readLine("Select drug number(s) (e.g. 1,3), 'all', or 0 to cancel: ");

            if (line.equals("0")) {
                return new int[0];
            }
            if (line.equalsIgnoreCase("all")) {
                return result.getSafeIndices();
            }
            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("[, ]+");
            List<Integer> selected = new ArrayList<>();
            boolean valid = true;

            for (String part : parts) {
                try {
                    int number = Integer.parseInt(part);
                    if (number < 1 || number > result.safeDrugs.size()) {
                        valid = false;
                        break;
                    }
                    int drugIndex = result.safeDrugs.get(number - 1).index;
                    if (!selected.contains(drugIndex)) {
                        selected.add(drugIndex);
                    }
                } catch (NumberFormatException e) {
                    valid = false;
                    break;
                }
            }

            if (valid && !selected.isEmpty()) {
                int[] indices = new int[selected.size()];
                for (int i = 0; i < selected.size(); i++) {
                    indices[i] = selected.get(i);
                }
                return indices;
            }

            System.out.println("Invalid selection. Enter numbers from the list, 'all', or 0.");
        }
    }

    // الأدمن

    private static void adminPortal() {
        System.out.println();
        System.out.println("--- ADMIN LOGIN ---");
        String password = readLine("Password: ");

        if (!AdminLogic.login(password)) {
            System.out.println("Access denied: incorrect password.");
            return;
        }

        System.out.println("Access granted.");

        boolean inAdmin = true;
        while (inAdmin) {
            printAdminMenu();
            int choice = readInt("Choose an option: ", 1, 6);
            switch (choice) {
                case 1:
                    AdminLogic.printDrugTable();
                    break;
                case 2:
                    addDrugFlow();
                    break;
                case 3:
                    updatePriceFlow();
                    break;
                case 4:
                    AdminLogic.printPatientLogs();
                    break;
                case 5:
                    AdminLogic.printPatientHistory(readRequired("Patient name: "));
                    break;
                case 6:
                    inAdmin = false;
                    break;
                default:
                    break;
            }
        }
    }

    private static void addDrugFlow() {
        System.out.println();
        System.out.println("--- ADD NEW DRUG ---");
        String name = readRequired("Drug name: ");
        String target = readRequired("Target disease / drug class: ");
        String contraindications = readLine("Contraindications / side effects (or 'None'): ");
        double price = readDouble("Price: ", 0, 1_000_000);

        if (AdminLogic.addDrug(name, target, contraindications, price)) {
            System.out.println("Drug added and drugs_db.csv updated.");
        } else {
            System.out.println("Could not add the drug. It may already exist or the data is invalid.");
        }
    }

    private static void updatePriceFlow() {
        System.out.println();
        System.out.println("--- UPDATE DRUG PRICE ---");
        String name = readRequired("Drug name: ");
        int index = MedicalLogic.findDrug(name);

        if (index == -1) {
            System.out.println("Drug not found.");
            return;
        }

        System.out.printf(Locale.ROOT, "Current price of %s: %.2f%n",
                Hospitaldata.drug_name[index], Hospitaldata.drug_price[index]);
        double price = readDouble("New price: ", 0, 1_000_000);

        if (AdminLogic.updateDrugPrice(name, price)) {
            System.out.println("Price updated and drugs_db.csv saved.");
        } else {
            System.out.println("Could not update the price.");
        }
    }

    // قراءة الإدخال

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return INPUT.nextLine().trim();
    }

    private static String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private static String readDisease(String prompt) {
        while (true) {
            String value = readRequired(prompt);
            if (value.length() > 60 || value.contains(";")) {
                System.out.println("This looks like a drug row, not a disease. Enter the disease only.");
                continue;
            }
            if (MedicalLogic.findDrug(value) != -1) {
                System.out.println("This is a drug name, not a disease. Enter the disease only.");
                continue;
            }
            return value;
        }
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // الإدخال غلط، هنطلب تانى
            }
            System.out.println("Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    private static double readDouble(String prompt, double min, double max) {
        while (true) {
            String value = readLine(prompt);
            try {
                double number = Double.parseDouble(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // الإدخال غلط، هنطلب تانى
            }
            System.out.println("Please enter a number between " + min + " and " + max + ".");
        }
    }

    private static String readGender() {
        while (true) {
            String value = readLine("Gender [1] Male [2] Female: ");
            if (value.equals("1") || value.equalsIgnoreCase("male")) {
                return "Male";
            }
            if (value.equals("2") || value.equalsIgnoreCase("female")) {
                return "Female";
            }
            System.out.println("Please choose 1 or 2.");
        }
    }

    private static String readChronicConditions(String previous) {
        String prompt = MedicalLogic.isNoCondition(previous)
                ? "Chronic conditions (e.g. Hypertension, Diabetes) or 'None': "
                : "New chronic conditions (e.g. Hypertension, Diabetes) or 'None': ";
        String value = readLine(prompt);
        return MedicalLogic.isNoCondition(value) ? "None" : value;
    }

    private static String displayConditions(String conditions) {
        return MedicalLogic.isNoCondition(conditions) ? "None" : conditions;
    }

    private static String shorten(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, max - 3) + "...";
    }

    private static boolean isYes(String answer) {
        return answer != null
                && (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes"));
    }
}