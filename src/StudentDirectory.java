import java.time.LocalDate;
import java.util.*;

// Each running server has one directory. A portfolio owns the student's applications.
final class StudentDirectory {
    private final Map<String,StudentPortfolio> students = new LinkedHashMap<>();
    private final List<Mentor> mentors = List.of(
        new Mentor("Dr. Rivera", "Software Engineering"),
        new Mentor("Dr. Kaya", "Computer Science"),
        new Mentor("Dr. Chen", "Information Systems"));
    private final List<Opportunity> opportunities;

    StudentDirectory() {
        LocalDate today = LocalDate.now();
        opportunities = List.of(
            new Opportunity("INT-01", "Software Engineering Intern", "Northstar Labs", 3.0, true, today.plusDays(21)),
            new Opportunity("INT-02", "Research Assistant", "Coastal Institute", 3.2, false, today.plusDays(30)),
            new Opportunity("INT-03", "Data Science Fellow", "Orbit Analytics", 3.5, true, today.plusDays(14)),
            new Opportunity("INT-04", "Web Development Intern", "Studio Folio", 2.5, true, today.plusDays(45)),
            new Opportunity("INT-05", "Product Design Intern", "Form Works", 2.5, true, today.minusDays(1)));

        var alex = add(new ResearchStudent("RS-101", "Alex Morgan", 3.72, "AI-assisted algorithms"),
            mentors.get(0), "Java", "Python", "SQL", "Git");
        alex.apply(opportunities.get(1), today.minusDays(9)).updateStatus(ApplicationStatus.INTERVIEW);
        alex.apply(opportunities.get(0), today.minusDays(4));
        var taylor = add(new InternshipStudent("IS-202", "Taylor Reed", 3.40, true),
            mentors.get(0), "Java", "Python");
        taylor.apply(opportunities.get(0), today.minusDays(6));
        add(new Student("ST-103", "Deniz Yılmaz", 2.95), null, "HTML", "CSS");
        add(new ResearchStudent("RS-104", "Maya Chen", 3.90, "Computer vision"),
            mentors.get(1), "Python", "OpenCV").apply(opportunities.get(2), today.minusDays(7))
            .updateStatus(ApplicationStatus.OFFER);
        add(new InternshipStudent("IS-205", "Noah Brooks", 3.25, false), mentors.get(2), "JavaScript", "CSS");
        add(new Student("ST-106", "Elif Demir", 3.10), null, "Java", "C++");
        add(new ResearchStudent("RS-107", "Leo Martin", 3.63, "Data visualization"),
            mentors.get(2), "R", "SQL");
    }

    private StudentPortfolio add(Student student, Mentor mentor, String... skills) {
        for (String skill : skills) student.addSkill(skill);
        var portfolio = new StudentPortfolio(student);
        portfolio.assignMentor(mentor);
        students.put(student.getStudentId(), portfolio);
        return portfolio;
    }

    List<Map<String,Object>> all() {
        return students.values().stream().map(this::describe).toList();
    }

    StudentPortfolio find(String id) {
        StudentPortfolio portfolio = students.get(normalizeId(id));
        if (portfolio == null) throw new NoSuchElementException("Student not found.");
        return portfolio;
    }

    void remove(String id) {
        students.remove(find(id).getStudent().getStudentId());
    }

    // A null path ID means POST. PUT replaces profile fields but keeps application history.
    StudentPortfolio save(String pathId, Map<String,Object> data) {
        String id = normalizeId(text(data, "studentId"));
        StudentPortfolio existing = pathId == null ? null : find(pathId);
        if (existing == null && students.containsKey(id)) {
            throw new IllegalStateException("This student ID is already in use.");
        }
        String name = text(data, "name");
        if (!(data.get("gpa") instanceof Number number)) {
            throw new IllegalArgumentException("GPA must be a number.");
        }
        double gpa = number.doubleValue();
        String type = data.containsKey("type") ? text(data, "type").toUpperCase(Locale.ROOT) : "GENERAL";
        Student student = switch (type) {
            case "GENERAL" -> new Student(id, name, gpa);
            case "RESEARCH" -> new ResearchStudent(id, name, gpa, text(data, "researchInterest"));
            case "INTERNSHIP" -> {
                if (!(data.get("needsVisaSponsorship") instanceof Boolean visa)) {
                    throw new IllegalArgumentException("needsVisaSponsorship must be true or false.");
                }
                yield new InternshipStudent(id, name, gpa, visa);
            }
            default -> throw new IllegalArgumentException("Unknown student track.");
        };
        if (!(data.getOrDefault("skills", List.of()) instanceof List<?> skills)) {
            throw new IllegalArgumentException("Skills must be a list of strings.");
        }
        for (Object item : skills) {
            if (!(item instanceof String skill) || skill.contains(",")) {
                throw new IllegalArgumentException("Enter each skill separately.");
            }
            student.addSkill(skill);
        }
        Mentor mentor = null;
        if (data.get("mentorName") != null) {
            String mentorName = text(data, "mentorName");
            mentor = mentors.stream().filter(m -> m.getName().equals(mentorName)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown mentor."));
        }
        // Do not touch the existing object until all replacement fields are valid.
        if (existing == null) return add(student, mentor);
        existing.getStudent().updateFrom(student);
        existing.assignMentor(mentor);
        return existing;
    }

    Application apply(StudentPortfolio portfolio, String code) {
        var choice = opportunities.stream().filter(o -> o.getCode().equals(code)).findFirst()
            .orElseThrow(() -> new NoSuchElementException("Opportunity not found."));
        if (portfolio.getApplications().stream().anyMatch(a -> a.getOpportunity() == choice)) {
            throw new IllegalStateException("Duplicate application.");
        }
        return portfolio.apply(choice, LocalDate.now());
    }

    Application application(StudentPortfolio portfolio, String code) {
        return portfolio.getApplications().stream()
            .filter(a -> a.getOpportunity().getCode().equals(code)).findFirst()
            .orElseThrow(() -> new NoSuchElementException("Application not found."));
    }

    static String text(Map<String,Object> data, String field) {
        if (!(data.get(field) instanceof String value) || value.isBlank()) {
            throw new IllegalArgumentException("Provide a value for " + field + ".");
        }
        return value.strip();
    }

    private static String normalizeId(String value) {
        if (!value.matches("[A-Za-z0-9_-]{1,32}")) {
            throw new IllegalArgumentException("Use 1–32 letters, digits, dashes or underscores for the ID.");
        }
        return value.toUpperCase(Locale.ROOT);
    }

    // Only expose the fields the client needs. Never serialize circular references.
    Map<String,Object> describe(StudentPortfolio p) {
        Student student = p.getStudent();
        Map<String,Object> fields = new LinkedHashMap<>();
        fields.put("studentId", student.getStudentId());
        fields.put("name", student.getName());
        fields.put("gpa", student.getGpa());
        fields.put("skills", student.getSkills());
        fields.put("profile", student.getProfile());
        if (student instanceof ResearchStudent researcher) {
            fields.put("type", "RESEARCH");
            fields.put("researchInterest", researcher.getResearchInterest());
        } else if (student instanceof InternshipStudent intern) {
            fields.put("type", "INTERNSHIP");
            fields.put("needsVisaSponsorship", intern.needsVisaSponsorship());
        } else {
            fields.put("type", "GENERAL");
        }
        fields.put("mentor", p.getMentor() == null ? null : mentorInfo(p.getMentor()));
        fields.put("applications", applications(p));
        return fields;
    }

    List<Map<String,Object>> applications(StudentPortfolio p) {
        return p.getApplications().stream().map(this::describe).toList();
    }

    Map<String,Object> describe(Application a) {
        Opportunity o = a.getOpportunity();
        return Map.of("code", o.getCode(), "title", o.getTitle(), "organization", o.getOrganization(),
            "submittedOn", a.getSubmittedOn(), "status", a.getStatus());
    }

    private Map<String,String> mentorInfo(Mentor m) {
        return Map.of("name", m.getName(), "department", m.getDepartment());
    }

    List<Map<String,String>> mentors() {
        return mentors.stream().map(this::mentorInfo).toList();
    }

    List<Map<String,Object>> opportunities() {
        return opportunities.stream().map(o -> Map.<String,Object>of(
            "code", o.getCode(), "title", o.getTitle(), "organization", o.getOrganization(),
            "minimumGpa", o.getMinimumGpa(), "visaSponsorship", o.offersVisaSponsorship(),
            "deadline", o.getDeadline(), "closed", LocalDate.now().isAfter(o.getDeadline()))).toList();
    }
}
