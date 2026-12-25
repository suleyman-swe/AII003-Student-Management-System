public class InternshipStudent extends Student {
    private boolean needsVisaSponsorship;

    public InternshipStudent(String id, String name, double gpa, boolean needsVisaSponsorship) {
        super(id, name, gpa);
        this.needsVisaSponsorship = needsVisaSponsorship;
    }

    public boolean needsVisaSponsorship() { return needsVisaSponsorship; }

    @Override public void updateFrom(Student edited) {
        super.updateFrom(edited);
        needsVisaSponsorship = ((InternshipStudent) edited).needsVisaSponsorship;
    }

    @Override public String getProfile() {
        return "[INTERNSHIP] " + super.getProfile()
            + " | Visa support needed: " + needsVisaSponsorship;
    }
}
