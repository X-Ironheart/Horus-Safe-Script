import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Scanner;

public class Hospitaldata {

public static final String DRUGS_FILE = "../drugs_db.csv";
public static final String PATIENTS_FILE = "../patients_log.csv";

public static int drugs_count = 0;
public static int dmax = 0; 
public static int patients_count = 0;
public static int pmax = 0; 

public static String [] drug_name;
public static String [] tdisease;
public static String [] cont;
public static double [] drug_price;

public static String [] patientName;
public static String [] patientAge;
public static String [] patientGender;
public static String [] patientDisease;
public static String [] patientChronic;
public static String [] patientDrug;
public static double [] patientBill;

public static void load_drugs_file() {

    drugs_count = 0;
    dmax = 0;
    File drugs_file = resolveFile(DRUGS_FILE);
    try {
        try(Scanner fileScanner = new Scanner(drugs_file)) {
            while (fileScanner.hasNextLine()) {
            String line = fileScanner.nextLine().trim();
                if (!line.isEmpty() && !line.contains("DrugName") && line.split(";").length == 4) {
                    dmax++;
                }
            }
        }
        
        drug_name = new String[dmax];
        tdisease = new String[dmax];
        cont = new String[dmax];
        drug_price = new double[dmax];
            
        try (Scanner fileScanner = new Scanner(drugs_file)) {
                while (fileScanner.hasNextLine() && drugs_count < dmax) {
                    String line = fileScanner.nextLine().trim();
                    if (!line.isEmpty() && !line.contains("DrugName")) {
                    String [] drug_details = line.split(";"); // تقسيم ال csv نحول الدوا ل Array 
                        if (drug_details.length == 4){
                            drug_name[drugs_count] = drug_details[0];
                            tdisease[drugs_count] = drug_details[1];
                            cont[drugs_count] = drug_details[2];
                            drug_price[drugs_count] = Double.parseDouble(drug_details[3]);
                            drugs_count++;
                    }
                }
            }
        }
    } catch (FileNotFoundException e) {
        System.out.println("ُError loading drug file [file not found]: " + DRUGS_FILE);
    }
}

public static void save_drugs_file(){
    try {
        PrintWriter writer = new PrintWriter(new FileWriter(resolveFile(DRUGS_FILE), false));
        writer.println("DrugName;TargetDisease;Contraindications;Price");
        for(int i= 0; i< drugs_count; i++){
            writer.println(drug_name[i] + ";" + tdisease[i] + ";" + cont[i] + ";" + drug_price[i]);
        }
        writer.close();
    } catch (IOException e) {
        System.out.print("Error while sving drug file [Check your format]"+ DRUGS_FILE);
    }
}

//ده هيبقا زي الميثود اللي فوق بس بكرا بقا ولا حاجه <<
public static void load_patientlogs_file() {
    patients_count = 0;
    pmax = 0;
    File patient_file = resolveFile(PATIENTS_FILE);

    try {
        try(Scanner fileScanner = new Scanner(patient_file)) {
            while (fileScanner.hasNextLine()) {
            String line = fileScanner.nextLine().trim();
                if (!line.isEmpty() && !line.contains("PatientName") && line.split(";",-1).length == 7) {
                    pmax++;
                }
            }
        }
        
        patientName = new String[pmax];
        patientAge = new String[pmax];
        patientGender = new String[pmax];
        patientDisease = new String[pmax];
        patientChronic = new String[pmax];
        patientDrug = new String[pmax];
        patientBill = new double[pmax];
            
        try (Scanner fileScanner = new Scanner(patient_file)) {
                while (fileScanner.hasNextLine() && patients_count < pmax) {
                    String line = fileScanner.nextLine().trim();
                    if (!line.isEmpty() && !line.contains("PatientName")) {
                    String [] patient_details = line.split(";",-1); // تقسيم ال csv نحول الدوا ل Array 
                        if (patient_details.length == 7){
                            patientName[patients_count] = patient_details[0];
                            patientAge[patients_count] = patient_details[1];
                            patientGender[patients_count] = patient_details[2];
                            patientDisease[patients_count] = patient_details[3];
                            patientChronic[patients_count] = patient_details[4];
                            patientDrug[patients_count] = patient_details[5];
                            patientBill[patients_count] = patient_details[6].isEmpty() ? 0.0 : Double.parseDouble(patient_details[6]);
                            patients_count++;
                    }
                }
            }
        }
// read from fileScanner انا طلع عيني علشان افهم في ايرور ليه ...-_-
    } catch (FileNotFoundException e) {
        System.out.println("ُError loading patient logs file [file not found]: " + PATIENTS_FILE);
    }
}

public static boolean save_patientlogs(String name, int age, String gender, String disease, String chronic, String drug, double bill) {
    String safeName = clean(name);
    String safeGender = clean(gender);
    String safeDisease = clean(disease);
    String safeChronic = clean(chronic);
    String safeDrug = clean(drug);

    String record = String.join(";", safeName, String.valueOf(age), safeGender,
            safeDisease, safeChronic, safeDrug, String.valueOf(bill));

    // 1. نضيفه في الملف على الهارد ديسك
    try {
        File file = resolveFile(PATIENTS_FILE);
        boolean isNewFile = !file.exists() || file.length() == 0;

        try (PrintWriter writer = new PrintWriter(new FileWriter(file, true))) {
            if (isNewFile) {
                writer.println("PatientName;Age;Gender;Disease;chronic;drug;bill");
            }
            writer.println(record);
        }
    } catch (IOException e) {
        System.out.println("Error saving patient log: " + e.getMessage());
        return false;
    }

    // 2. نحدث المصفوفات في الذاكرة
    ensurePatientCapacity(patients_count + 1);
    patientName[patients_count] = safeName;
    patientAge[patients_count] = String.valueOf(age);
    patientGender[patients_count] = safeGender;
    patientDisease[patients_count] = safeDisease;
    patientChronic[patients_count] = safeChronic;
    patientDrug[patients_count] = safeDrug;
    patientBill[patients_count] = bill;
    patients_count++;
    pmax = patientName.length;
    return true;
}

public static boolean update_patient(int index, String name, int age, String gender,
                                    String disease, String chronic, String drug, double bill) {
    if (patientName == null || index < 0 || index >= patients_count || bill < 0) {
        return false;
    }

    String safeName = clean(name);
    String safeGender = clean(gender);
    String safeDisease = clean(disease);
    String safeChronic = clean(chronic);
    String safeDrug = clean(drug);
    if (safeName.isEmpty() || safeDisease.isEmpty()) {
        return false;
    }

    String oldName = patientName[index];
    String oldAge = patientAge[index];
    String oldGender = patientGender[index];
    String oldDisease = patientDisease[index];
    String oldChronic = patientChronic[index];
    String oldDrug = patientDrug[index];
    double oldBill = patientBill[index];

    patientName[index] = safeName;
    patientAge[index] = String.valueOf(age);
    patientGender[index] = safeGender;
    patientDisease[index] = safeDisease;
    patientChronic[index] = safeChronic;
    patientDrug[index] = safeDrug;
    patientBill[index] = bill;

    String record = String.join(";", safeName, String.valueOf(age), safeGender,
            safeDisease, safeChronic, safeDrug, String.valueOf(bill));

    if (!writePatientRecord(index, record)) {
        patientName[index] = oldName;
        patientAge[index] = oldAge;
        patientGender[index] = oldGender;
        patientDisease[index] = oldDisease;
        patientChronic[index] = oldChronic;
        patientDrug[index] = oldDrug;
        patientBill[index] = oldBill;
        return false;
    }
    return true;
}

private static boolean writePatientRecord(int index, String record) {
    File file = resolveFile(PATIENTS_FILE);
    if (!file.exists()) {
        return writeAllPatients(file);
    }

    java.util.ArrayList<String> lines = new java.util.ArrayList<>();
    try (Scanner scanner = new Scanner(file)) {
        while (scanner.hasNextLine()) {
            lines.add(scanner.nextLine());
        }
    } catch (FileNotFoundException e) {
        return false;
    }

    int seen = 0;
    for (int i = 0; i < lines.size(); i++) {
        String trimmed = lines.get(i).trim();
        if (trimmed.isEmpty() || trimmed.contains("PatientName")) {
            continue;
        }
        if (trimmed.split(";", -1).length != 7) {
            continue;
        }
        if (seen == index) {
            lines.set(i, record);
            try (PrintWriter writer = new PrintWriter(new FileWriter(file, false))) {
                for (String line : lines) {
                    writer.println(line);
                }
                return true;
            } catch (IOException e) {
                System.out.println("Error updating patient log: " + e.getMessage());
                return false;
            }
        }
        seen++;
    }

    // The row was not found on disk (external edit); rebuild from memory.
    return writeAllPatients(file);
}

private static boolean writeAllPatients(File file) {
    try (PrintWriter writer = new PrintWriter(new FileWriter(file, false))) {
        writer.println("PatientName;Age;Gender;Disease;chronic;drug;bill");
        for (int i = 0; i < patients_count; i++) {
            writer.println(String.join(";", patientName[i], patientAge[i], patientGender[i],
                    patientDisease[i], patientChronic[i], patientDrug[i],
                    String.valueOf(patientBill[i])));
        }
        return true;
    } catch (IOException e) {
        System.out.println("Error saving patient log: " + e.getMessage());
        return false;
    }
}

public static void add_drug(String name, String targetDisease, String contraindications, double price) {
    ensureDrugCapacity(drugs_count + 1);
    drug_name[drugs_count] = clean(name);
    tdisease[drugs_count] = clean(targetDisease);
    cont[drugs_count] = clean(contraindications);
    drug_price[drugs_count] = price;
    drugs_count++;
    dmax = drug_name.length;
}

private static void ensureDrugCapacity(int needed) {
    if (drug_name != null && drug_name.length >= needed) {
        return;
    }
    int current = drug_name == null ? 0 : drug_name.length;
    int newCapacity = Math.max(needed, Math.max(4, current * 2));
    drug_name = java.util.Arrays.copyOf(drug_name == null ? new String[0] : drug_name, newCapacity);
    tdisease = java.util.Arrays.copyOf(tdisease == null ? new String[0] : tdisease, newCapacity);
    cont = java.util.Arrays.copyOf(cont == null ? new String[0] : cont, newCapacity);
    drug_price = java.util.Arrays.copyOf(drug_price == null ? new double[0] : drug_price, newCapacity);
    dmax = newCapacity;
}

private static void ensurePatientCapacity(int needed) {
    if (patientName != null && patientName.length >= needed) {
        return;
    }
    int current = patientName == null ? 0 : patientName.length;
    int newCapacity = Math.max(needed, Math.max(4, current * 2));
    patientName = java.util.Arrays.copyOf(patientName == null ? new String[0] : patientName, newCapacity);
    patientAge = java.util.Arrays.copyOf(patientAge == null ? new String[0] : patientAge, newCapacity);
    patientGender = java.util.Arrays.copyOf(patientGender == null ? new String[0] : patientGender, newCapacity);
    patientDisease = java.util.Arrays.copyOf(patientDisease == null ? new String[0] : patientDisease, newCapacity);
    patientChronic = java.util.Arrays.copyOf(patientChronic == null ? new String[0] : patientChronic, newCapacity);
    patientDrug = java.util.Arrays.copyOf(patientDrug == null ? new String[0] : patientDrug, newCapacity);
    patientBill = java.util.Arrays.copyOf(patientBill == null ? new double[0] : patientBill, newCapacity);
    pmax = newCapacity;
}

public static File resolveFile(String configuredPath) {
    File configured = new File(configuredPath);
    File nameOnly = new File(configured.getName());

    // شغال من root المشروع
    if (new File("src").isDirectory() || new File("README.md").exists()) {
        return nameOnly;
    }

    // شغال من bin أو أى مكان تانى
    if (configured.exists()) {
        return configured;
    }
    if (nameOnly.exists()) {
        return nameOnly;
    }

    File parent = new File("..", configured.getName());
    if (parent.exists()) {
        return parent;
    }

    return configuredPath.startsWith("..") ? nameOnly : configured;
}

private static String clean(String value) {
    if (value == null) {
        return "";
    }
    return value.replace(";", ",").replace("\r", " ").replace("\n", " ").trim();
}
}