import java.util.Locale;

// بيانات الأدمن وإدارة الأدوية
public class AdminLogic {

    public static final String PASSWORD_ENV = "HORUS_ADMIN_PASSWORD";
    public static final String DEFAULT_PASSWORD = "admin123";

    public static String getExpectedPassword() {
        String fromEnvironment = System.getenv(PASSWORD_ENV);
        if (fromEnvironment != null && !fromEnvironment.isBlank()) {
            return fromEnvironment;
        }
        return DEFAULT_PASSWORD;
    }

    public static boolean login(String password) {
        return password != null && password.equals(getExpectedPassword());
    }

    // إدارة الأدوية

    public static boolean addDrug(String name, String targetDisease, String contraindications, double price) {
        if (name == null || name.trim().isEmpty()
                || targetDisease == null || targetDisease.trim().isEmpty()
                || price < 0) {
            return false;
        }
        if (MedicalLogic.findDrug(name) != -1) {
            return false;
        }

        Hospitaldata.add_drug(
                name.trim(),
                targetDisease.trim(),
                contraindications == null || contraindications.trim().isEmpty()
                        ? "None"
                        : contraindications.trim(),
                price
        );
        Hospitaldata.save_drugs_file();
        return true;
    }

    public static boolean updateDrugPrice(String name, double newPrice) {
        if (newPrice < 0) {
            return false;
        }
        int index = MedicalLogic.findDrug(name);
        if (index == -1) {
            return false;
        }
        Hospitaldata.drug_price[index] = newPrice;
        Hospitaldata.save_drugs_file();
        return true;
    }

    public static boolean updateDrug(String currentName, String newName, String targetDisease,
                                     String contraindications, double price) {
        int index = MedicalLogic.findDrug(currentName);
        if (index == -1 || newName == null || newName.trim().isEmpty() || price < 0) {
            return false;
        }
        int duplicate = MedicalLogic.findDrug(newName);
        if (duplicate != -1 && duplicate != index) {
            return false;
        }

        Hospitaldata.drug_name[index] = newName.trim();
        Hospitaldata.tdisease[index] = targetDisease == null ? "" : targetDisease.trim();
        Hospitaldata.cont[index] = contraindications == null ? "None" : contraindications.trim();
        Hospitaldata.drug_price[index] = price;
        Hospitaldata.save_drugs_file();
        return true;
    }

    // إدارة المرضى

    public static boolean updatePatient(int index, String name, int age, String gender,
                                       String disease, String chronic, String drug, double bill) {
        if (!MedicalLogic.isValidPatient(index)) {
            return false;
        }
        if (name == null || name.trim().isEmpty()
                || age < 1 || age > 120
                || gender == null || gender.trim().isEmpty()
                || disease == null || disease.trim().isEmpty()
                || bill < 0) {
            return false;
        }

        String chronicValue = MedicalLogic.isNoCondition(chronic) ? "None" : chronic.trim();
        String drugValue = drug == null || drug.trim().isEmpty() ? "None" : drug.trim();
        return Hospitaldata.update_patient(index, name.trim(), age, gender.trim(),
                disease.trim(), chronicValue, drugValue, bill);
    }

    // التقارير

    public static void printDrugTable() {
        System.out.println();
        System.out.println("---------------------------------------------------------------------------------------------");
        System.out.printf(Locale.ROOT, "%-3s %-26s %-32s %-28s %10s%n",
                "#", "Drug", "Target disease", "Contraindications", "Price");
        System.out.println("---------------------------------------------------------------------------------------------");

        if (Hospitaldata.drug_name == null || Hospitaldata.drugs_count == 0) {
            System.out.println("No drugs loaded.");
            System.out.println("---------------------------------------------------------------------------------------------");
            return;
        }

        for (int i = 0; i < Hospitaldata.drugs_count; i++) {
            System.out.printf(Locale.ROOT, "%-3d %-26s %-32s %-28s %10.2f%n",
                    i + 1,
                    fit(Hospitaldata.drug_name[i], 26),
                    fit(Hospitaldata.tdisease[i], 32),
                    fit(Hospitaldata.cont[i], 28),
                    Hospitaldata.drug_price[i]);
        }
        System.out.println("---------------------------------------------------------------------------------------------");
    }

    public static void printPatientLogs() {
        System.out.println();
        System.out.println("---------------------------------------------------------------------------------------------------------");
        System.out.printf(Locale.ROOT, "%-3s %-20s %-5s %-8s %-18s %-28s %-30s %10s%n",
                "#", "Patient", "Age", "Gender", "Disease", "Chronic conditions", "Prescribed drug", "Bill");
        System.out.println("---------------------------------------------------------------------------------------------------------");

        if (Hospitaldata.patientName == null || Hospitaldata.patients_count == 0) {
            System.out.println("No patient visits recorded.");
            System.out.println("---------------------------------------------------------------------------------------------------------");
            return;
        }

        for (int i = 0; i < Hospitaldata.patients_count; i++) {
            System.out.printf(Locale.ROOT, "%-3d %-20s %-5s %-8s %-18s %-28s %-30s %10.2f%n",
                    i + 1,
                    fit(Hospitaldata.patientName[i], 20),
                    fit(Hospitaldata.patientAge[i], 5),
                    fit(Hospitaldata.patientGender[i], 8),
                    fit(Hospitaldata.patientDisease[i], 18),
                    fit(Hospitaldata.patientChronic[i], 28),
                    fit(Hospitaldata.patientDrug[i], 30),
                    Hospitaldata.patientBill[i]);
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    public static void printPatientHistory(String patientName) {
        if (patientName == null || patientName.trim().isEmpty()) {
            System.out.println("Patient name is required.");
            return;
        }

        boolean found = false;
        System.out.println();
        System.out.println("Visit history for: " + patientName.trim());
        System.out.println("---------------------------------------------------------------------------------------------");

        for (int i = 0; i < Hospitaldata.patients_count; i++) {
            if (!patientName.trim().equalsIgnoreCase(Hospitaldata.patientName[i])) {
                continue;
            }
            found = true;
            System.out.printf(Locale.ROOT,
                    "#%d | Age: %s | Gender: %s | Disease: %s | Chronic: %s | Drug: %s | Bill: %.2f%n",
                    i + 1,
                    Hospitaldata.patientAge[i],
                    Hospitaldata.patientGender[i],
                    Hospitaldata.patientDisease[i],
                    Hospitaldata.patientChronic[i],
                    Hospitaldata.patientDrug[i],
                    Hospitaldata.patientBill[i]);
        }

        if (!found) {
            System.out.println("No visits found for this patient.");
        }
        System.out.println("---------------------------------------------------------------------------------------------");
    }

    private static String fit(String text, int width) {
        if (text == null) {
            return "";
        }
        if (text.length() <= width) {
            return text;
        }
        if (width <= 3) {
            return text.substring(0, width);
        }
        return text.substring(0, width - 3) + "...";
    }
}