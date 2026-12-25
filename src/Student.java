import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class Student {
    private final String studentId;
    private String name;
    private double gpa;
    private final List<String> skills = new ArrayList<>();

    public Student(String studentId, String name, double gpa) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        this.studentId = studentId.strip();
        setName(name);
        setGpa(gpa);
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public double getGpa() { return gpa; }
    public List<String> getSkills() { return Collections.unmodifiableList(skills); }

    public void setName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A name is required.");
        }
        name = value.strip();
    }

    public void setGpa(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 4) {
            throw new IllegalArgumentException("GPA must be between 0 and 4.");
        }
        gpa = value;
    }

    public void addSkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("A skill cannot be empty.");
        }
        String value = skill.strip();
        if (skills.stream().noneMatch(value::equalsIgnoreCase)) skills.add(value);
    }

    // Update the same object so its existing applications still point to it.
    public void updateFrom(Student edited) {
        if (!studentId.equals(edited.studentId) || getClass() != edited.getClass()) {
            throw new IllegalArgumentException("Student ID and track cannot change.");
        }
        if (edited == this) return;
        name = edited.name;
        gpa = edited.gpa;
        skills.clear();
        skills.addAll(edited.skills);
    }

    public String getProfile() {
        return name + " (" + studentId + ") | GPA " + String.format(Locale.US, "%.2f", gpa);
    }
}
