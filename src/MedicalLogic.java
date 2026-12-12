import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// هنا بنفلتر الأدوية على حسب المرض والأمراض المزمنة
public class MedicalLogic {

    public static class DrugCheck {
        public final int index;
        public final String name;
        public final String targetDisease;
        public final String contraindications;
        public final double price;
        public final boolean safe;
        public final String warning;

        public DrugCheck(int index, String name, String targetDisease,
                         String contraindications, double price,
                         boolean safe, String warning) {
            this.index = index;
            this.name = name;
            this.targetDisease = targetDisease;
            this.contraindications = contraindications;
            this.price = price;
            this.safe = safe;
            this.warning = warning;
        }

        @Override
        public String toString() {
            if (safe) {
                return name + " (" + targetDisease + ") - " + formatPrice(price);
            }
            return name + " [BLOCKED: " + warning + "]";
        }
    }

    public static class PrescriptionResult {
        public final String disease;
        public final String chronicConditions;
        public final String safetyConditions;
        public final List<DrugCheck> safeDrugs = new ArrayList<>();
        public final List<DrugCheck> blockedDrugs = new ArrayList<>();
        public int matchedCount = 0;

        public PrescriptionResult(String disease, String chronicConditions) {
            this.disease = disease == null ? "" : disease.trim();
            this.chronicConditions = chronicConditions == null ? "" : chronicConditions.trim();
            this.safetyConditions = safetyConditions(this.disease, this.chronicConditions);
        }

        public boolean hasMatches() {
            return matchedCount > 0;
        }

        public boolean hasSafeDrugs() {
            return !safeDrugs.isEmpty();
        }

        public int[] getSafeIndices() {
            int[] indices = new int[safeDrugs.size()];
            for (int i = 0; i < safeDrugs.size(); i++) {
                indices[i] = safeDrugs.get(i).index;
            }
            return indices;
        }

        public String[] getSafeNames() {
            String[] names = new String[safeDrugs.size()];
            for (int i = 0; i < safeDrugs.size(); i++) {
                names[i] = safeDrugs.get(i).name;
            }
            return names;
        }

        public double getEstimatedBill() {
            return calculateBill(getSafeIndices());
        }

        public String buildReport() {
            StringBuilder report = new StringBuilder();
            report.append("Disease: ").append(disease.isEmpty() ? "-" : disease).append(System.lineSeparator());
            report.append("Chronic conditions: ")
                    .append(isNoCondition(chronicConditions) ? "None" : chronicConditions)
                    .append(System.lineSeparator());

            if (matchedCount == 0) {
                report.append("No medication in the database matches this disease.")
                        .append(System.lineSeparator());
                return report.toString();
            }

            report.append(System.lineSeparator())
                    .append("Safe medications (").append(safeDrugs.size()).append("):")
                    .append(System.lineSeparator());
            if (safeDrugs.isEmpty()) {
                report.append("  (none)").append(System.lineSeparator());
            } else {
                for (DrugCheck drug : safeDrugs) {
                    report.append(String.format(Locale.ROOT, "  %-30s %10.2f%n",
                            drug.name, drug.price));
                }
            }

            report.append(System.lineSeparator())
                    .append("Blocked medications (").append(blockedDrugs.size()).append("):")
                    .append(System.lineSeparator());
            if (blockedDrugs.isEmpty()) {
                report.append("  (none)").append(System.lineSeparator());
            } else {
                for (DrugCheck drug : blockedDrugs) {
                    report.append("  [X] ").append(drug.name)
                            .append(" -> ").append(drug.warning)
                            .append(System.lineSeparator());
                }
            }
            return report.toString();
        }
    }

    // كلمات ليها نفس المعنى الطبى زى Heart و cardiac
    private static final String[][] CONDITION_GROUPS = {
            {"heart", "cardiac", "cardiovascular", "hypertension", "blood pressure", "angina", "arrhythmia"},
            {"kidney", "renal", "nephro", "dialysis"},
            {"liver", "hepatic", "hepatitis", "cirrhosis"},
            {"ulcer", "peptic", "gastric", "gastritis"},
            {"asthma", "respiratory", "bronchial", "breathing", "copd", "emphysema"},
            {"diabetes", "diabetic", "sugar", "glucose", "insulin"},
            {"pregnancy", "pregnant", "breastfeeding", "lactation", "nursing"},
            {"bleeding", "coagulation", "hemorrhage", "bruising", "clotting", "thrombosis"},
            {"glaucoma", "eye pressure"},
            {"thyroid", "hyperthyroid", "hypothyroid"},
            {"epilepsy", "seizure", "convulsion"},
            {"gout", "uric acid"},
            {"anemia", "anaemia", "blood disorder"},
            {"prostate", "urinary", "bladder"}
    };

    // كلمات بتوصف نفس نوع العلاج زى Analgesic و Headache
    private static final String[][] DISEASE_GROUPS = {
            {"headache", "migraine", "pain", "ache", "analgesic", "neuralgia"},
            {"fever", "temperature", "antipyretic", "pyrexia"},
            {"cold", "flu", "influenza", "cough", "sore throat", "congestion", "analgesic", "antipyretic"},
            {"inflammation", "inflammatory", "anti inflammatory", "swelling", "arthritis"},
            {"clot", "anticoagulant", "blood thinner", "prophylaxis"},
            {"allergy", "allergic", "antihistamine"},
            {"infection", "antibiotic", "bacterial"},
            {"stomach", "gastric", "acid", "reflux", "heartburn"},
            {"blood pressure", "hypertension", "cardiac", "heart"},
            {"diabetes", "glucose", "sugar", "diabetic"},
            {"child", "children", "pediatric", "infant"},
            {"eye", "ophthalmic", "glaucoma"}
    };

    // قواعد زيادة للأمان لو الـ CSV مش كاتب الخطر صريح
    private static final String[][] SPECIAL_RULES = {
            {"asthma", "anti inflammatory", "Anti-inflammatory (NSAID) drugs can trigger asthma attacks"},
            {"kidney", "anti inflammatory", "Anti-inflammatory (NSAID) drugs can reduce kidney function"},
            {"heart", "anti inflammatory", "Anti-inflammatory (NSAID) drugs can raise blood pressure"},
            {"ulcer", "anti inflammatory", "Anti-inflammatory (NSAID) drugs can worsen ulcers and cause bleeding"},
            {"ulcer", "anticoagulant", "Anticoagulant drugs increase the risk of bleeding with ulcers"},
            {"pregnancy", "anti inflammatory", "Anti-inflammatory (NSAID) drugs are unsafe in late pregnancy"}
    };

    // Spelling-safe choices shown by the autocomplete fields.
    private static final String[] DISEASE_SUGGESTIONS = {
            "Headache", "Migraine", "Muscle pain", "Toothache", "Fever",
            "Cold / flu", "Sore throat", "Inflammation / arthritis",
            "Clot prevention", "High blood pressure", "Child fever"
    };

    private static final String[] CONDITION_SUGGESTIONS = {
            "None", "Hypertension", "Heart disease", "Kidney disease", "Liver disease",
            "Peptic ulcer", "Asthma", "Diabetes", "Pregnancy", "Bleeding disorder",
            "Glaucoma", "Thyroid disorder", "Epilepsy", "Gout", "Anemia", "Prostate disease"
    };

    public static String[] suggestedDiseases() {
        return DISEASE_SUGGESTIONS.clone();
    }

    public static String[] suggestedConditions() {
        return CONDITION_SUGGESTIONS.clone();
    }

    // دوال المريض

    public static int findPatient(String patientName) {
        if (patientName == null || patientName.trim().isEmpty() || Hospitaldata.patientName == null) {
            return -1;
        }
        String wanted = patientName.trim();
        for (int i = Hospitaldata.patients_count - 1; i >= 0; i--) {
            if (wanted.equalsIgnoreCase(Hospitaldata.patientName[i])) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isValidPatient(int index) {
        return Hospitaldata.patientName != null
                && index >= 0
                && index < Hospitaldata.patients_count;
    }

    public static String getPatientChronic(int patientIndex) {
        return isValidPatient(patientIndex) ? Hospitaldata.patientChronic[patientIndex] : "";
    }

    public static String getPatientDisease(int patientIndex) {
        return isValidPatient(patientIndex) ? Hospitaldata.patientDisease[patientIndex] : "";
    }

    public static String getPatientDrug(int patientIndex) {
        return isValidPatient(patientIndex) ? Hospitaldata.patientDrug[patientIndex] : "";
    }

    public static String getPatientGender(int patientIndex) {
        return isValidPatient(patientIndex) ? Hospitaldata.patientGender[patientIndex] : "";
    }

    public static double getPatientBill(int patientIndex) {
        return isValidPatient(patientIndex) ? Hospitaldata.patientBill[patientIndex] : 0.0;
    }

    public static int getPatientAge(int patientIndex) {
        if (!isValidPatient(patientIndex)) {
            return 0;
        }
        try {
            return Integer.parseInt(Hospitaldata.patientAge[patientIndex].trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // دوال الأدوية

    public static boolean isValidDrug(int index) {
        return Hospitaldata.drug_name != null
                && index >= 0
                && index < Hospitaldata.drugs_count;
    }

    public static int findDrug(String drugName) {
        if (drugName == null || drugName.trim().isEmpty() || Hospitaldata.drug_name == null) {
            return -1;
        }
        String wanted = drugName.trim();
        for (int i = Hospitaldata.drugs_count - 1; i >= 0; i--) {
            if (wanted.equalsIgnoreCase(Hospitaldata.drug_name[i])) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isTargetDiseaseMatch(int drugIndex, String disease) {
        if (!isValidDrug(drugIndex) || disease == null || disease.trim().isEmpty()) {
            return false;
        }
        String target = Hospitaldata.tdisease[drugIndex];
        if (containsPhrase(target, disease) || containsPhrase(disease, target)) {
            return true;
        }
        for (String[] group : DISEASE_GROUPS) {
            if (groupMatches(group, target) && groupMatches(group, disease)) {
                return true;
            }
        }
        return false;
    }

    // فحص الأمان

    public static String getConflictReason(int drugIndex, String chronicConditions) {
        if (!isValidDrug(drugIndex) || isNoCondition(chronicConditions)) {
            return null;
        }

        String contraindications = Hospitaldata.cont[drugIndex];
        String[] conditions = splitConditions(chronicConditions);

        if (!isNoCondition(contraindications)) {
            for (String condition : conditions) {
                if (containsPhrase(contraindications, condition)) {
                    return "Contraindicated for \"" + condition + "\"";
                }
                if (sameConditionFamily(condition, contraindications)) {
                    return "Contraindicated for \"" + condition + "\"";
                }
            }
        }

        String target = Hospitaldata.tdisease[drugIndex];
        for (String[] rule : SPECIAL_RULES) {
            if (conditionsContain(conditions, rule[0])
                    && (containsPhrase(target, rule[1]) || containsPhrase(contraindications, rule[1]))) {
                return rule[2];
            }
        }

        return null;
    }

    public static boolean isDrugSafe(int drugIndex, String chronicConditions) {
        return getConflictReason(drugIndex, chronicConditions) == null;
    }

    public static DrugCheck checkDrug(int drugIndex, String chronicConditions) {
        if (!isValidDrug(drugIndex)) {
            return null;
        }
        String warning = getConflictReason(drugIndex, chronicConditions);
        return new DrugCheck(
                drugIndex,
                Hospitaldata.drug_name[drugIndex],
                Hospitaldata.tdisease[drugIndex],
                Hospitaldata.cont[drugIndex],
                Hospitaldata.drug_price[drugIndex],
                warning == null,
                warning
        );
    }

    /**
     * Chronic conditions plus any active disease that is itself a known
     * long-term risk (for example high blood pressure or a peptic ulcer).
     * Simple symptoms such as headache are not added, so a side-effect keyword
     * in the drug data never blocks a valid treatment by mistake.
     */
    public static String safetyConditions(String disease, String chronicConditions) {
        List<String> combined = new ArrayList<>();
        addConditions(combined, chronicConditions);
        for (String active : splitConditions(disease)) {
            if (matchesKnownConditionFamily(active)) {
                addCondition(combined, active);
            }
        }
        return String.join(", ", combined);
    }

    private static void addConditions(List<String> target, String text) {
        for (String condition : splitConditions(text)) {
            addCondition(target, condition);
        }
    }

    private static void addCondition(List<String> target, String condition) {
        if (condition == null || condition.isBlank()) {
            return;
        }
        for (String existing : target) {
            if (existing.equalsIgnoreCase(condition.trim())) {
                return;
            }
        }
        target.add(condition.trim());
    }

    private static boolean matchesKnownConditionFamily(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        for (String[] group : CONDITION_GROUPS) {
            if (groupMatches(group, text)) {
                return true;
            }
        }
        return false;
    }

    // فلترة الأدوية

    public static PrescriptionResult analyze(String disease, String chronicConditions) {
        PrescriptionResult result = new PrescriptionResult(disease, chronicConditions);

        if (Hospitaldata.drug_name == null || disease == null || disease.trim().isEmpty()) {
            return result;
        }

        String[] activeDiseases = splitConditions(disease);
        if (activeDiseases.length == 0) {
            return result;
        }

        for (int i = 0; i < Hospitaldata.drugs_count; i++) {
            boolean matches = false;
            for (String activeDisease : activeDiseases) {
                if (isTargetDiseaseMatch(i, activeDisease)) {
                    matches = true;
                    break;
                }
            }
            if (!matches) {
                continue;
            }
            result.matchedCount++;

            String warning = getConflictReason(i, result.safetyConditions);
            DrugCheck check = new DrugCheck(
                    i,
                    Hospitaldata.drug_name[i],
                    Hospitaldata.tdisease[i],
                    Hospitaldata.cont[i],
                    Hospitaldata.drug_price[i],
                    warning == null,
                    warning
            );

            if (check.safe) {
                result.safeDrugs.add(check);
            } else {
                result.blockedDrugs.add(check);
            }
        }

        return result;
    }

    public static PrescriptionResult analyzeForPatient(int patientIndex, String newDisease) {
        return analyze(newDisease, getPatientChronic(patientIndex));
    }

    public static int[] getSafeDrugIndices(String disease, String chronicConditions) {
        return analyze(disease, chronicConditions).getSafeIndices();
    }

    public static int[] getBlockedDrugIndices(String disease, String chronicConditions) {
        PrescriptionResult result = analyze(disease, chronicConditions);
        int[] indices = new int[result.blockedDrugs.size()];
        for (int i = 0; i < result.blockedDrugs.size(); i++) {
            indices[i] = result.blockedDrugs.get(i).index;
        }
        return indices;
    }

    public static String[] getSafeDrugNames(String disease, String chronicConditions) {
        return analyze(disease, chronicConditions).getSafeNames();
    }

    // الفاتورة

    public static double calculateBill(int[] drugIndices) {
        if (drugIndices == null) {
            return 0.0;
        }
        double total = 0.0;
        for (int index : drugIndices) {
            if (isValidDrug(index)) {
                total += Hospitaldata.drug_price[index];
            }
        }
        return total;
    }

    public static double calculateBill(String drugNames) {
        if (drugNames == null || drugNames.trim().isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        String[] names = drugNames.split("\\s*(?:[,+;]|\\band\\b)\\s*");
        for (String name : names) {
            int index = findDrug(name);
            if (index != -1) {
                total += Hospitaldata.drug_price[index];
            }
        }
        return total;
    }

    public static String joinDrugNames(int[] drugIndices) {
        if (drugIndices == null) {
            return "";
        }
        StringBuilder names = new StringBuilder();
        for (int index : drugIndices) {
            if (!isValidDrug(index)) {
                continue;
            }
            if (names.length() > 0) {
                names.append(" + ");
            }
            names.append(Hospitaldata.drug_name[index]);
        }
        return names.toString();
    }

    public static String joinDrugNamesWithPrices(int[] drugIndices) {
        if (drugIndices == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (int index : drugIndices) {
            if (!isValidDrug(index)) {
                continue;
            }
            if (text.length() > 0) {
                text.append(" + ");
            }
            text.append(Hospitaldata.drug_name[index])
                    .append(" (")
                    .append(formatPrice(Hospitaldata.drug_price[index]))
                    .append(")");
        }
        return text.toString();
    }

    // الحفظ

    public static boolean saveVisit(String name, int age, String gender, String disease,
                                    String chronic, String drug, double bill) {
        return Hospitaldata.save_patientlogs(name, age, gender, disease, chronic, drug, bill);
    }

    // دوال مساعدة

    public static boolean isNoCondition(String text) {
        if (text == null) {
            return true;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty()
                || value.equals("no")
                || value.equals("none")
                || value.equals("n/a")
                || value.equals("na")
                || value.equals("-")
                || value.equals("nothing")
                || value.equals("healthy")
                || value.equals("no chronic conditions");
    }

    public static String[] splitConditions(String text) {
        if (isNoCondition(text)) {
            return new String[0];
        }
        String[] raw = text.split("\\s*(?:[,;/|]|(?i)\\band\\b)\\s*");
        List<String> conditions = new ArrayList<>();
        for (String part : raw) {
            String condition = part.trim();
            if (condition.isEmpty() || isNoCondition(condition)) {
                continue;
            }
            boolean duplicate = false;
            for (String existing : conditions) {
                if (existing.equalsIgnoreCase(condition)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                conditions.add(condition);
            }
        }
        return conditions.toArray(new String[0]);
    }

    private static boolean conditionsContain(String[] conditions, String keyword) {
        for (String condition : conditions) {
            if (conditionMatches(condition, keyword)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameConditionFamily(String condition, String text) {
        for (String[] group : CONDITION_GROUPS) {
            if (groupMatches(group, condition) && groupMatches(group, text)) {
                return true;
            }
        }
        return false;
    }

    private static boolean conditionMatches(String condition, String text) {
        if (containsPhrase(text, condition)) {
            return true;
        }
        return sameConditionFamily(condition, text);
    }

    private static boolean groupMatches(String[] group, String text) {
        for (String word : group) {
            if (containsPhrase(text, word)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsPhrase(String text, String phrase) {
        if (text == null || phrase == null) {
            return false;
        }
        String haystack = " " + normalize(text) + " ";
        String needle = normalize(phrase);
        if (needle.isEmpty()) {
            return false;
        }
        return haystack.contains(" " + needle + " ")
                || haystack.contains(" " + needle + "s ")
                || haystack.contains(" " + needle + "es ");
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    private static String formatPrice(double price) {
        return String.format(Locale.ROOT, "%.2f", price);
    }
}