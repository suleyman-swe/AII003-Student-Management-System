public class ResearchStudent extends Student {
    private String researchInterest;

    public ResearchStudent(String id, String name, double gpa, String researchInterest) {
        super(id, name, gpa);
        if (researchInterest == null || researchInterest.isBlank()) {
            throw new IllegalArgumentException("Research interest is required.");
        }
        this.researchInterest = researchInterest.strip();
    }

    public String getResearchInterest() { return researchInterest; }

    @Override public void updateFrom(Student edited) {
        super.updateFrom(edited);
        researchInterest = ((ResearchStudent) edited).researchInterest;
    }

    @Override public String getProfile() {
        return "[RESEARCH] " + super.getProfile() + " | Interest: " + researchInterest;
    }
}
