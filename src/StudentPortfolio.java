import java.time.LocalDate;
import java.util.*;
public class StudentPortfolio {
    private final Student student;
    private final List<Application> applications=new ArrayList<>();
    private Mentor mentor;
    public StudentPortfolio(Student student){this.student=Objects.requireNonNull(student);}
    public void assignMentor(Mentor mentor){this.mentor=mentor;}
    public Mentor getMentor(){return mentor;}
    public Student getStudent(){return student;}
    public List<Application> getApplications(){return Collections.unmodifiableList(applications);}
    public Application apply(Opportunity opportunity,LocalDate today){
        Objects.requireNonNull(opportunity);Objects.requireNonNull(today);
        if(today.isAfter(opportunity.getDeadline()))throw new IllegalArgumentException("Deadline has passed");
        if(student.getGpa()<opportunity.getMinimumGpa())throw new IllegalArgumentException("GPA below requirement");
        if(student instanceof InternshipStudent && ((InternshipStudent)student).needsVisaSponsorship() && !opportunity.offersVisaSponsorship())throw new IllegalArgumentException("Visa sponsorship unavailable");
        for(Application a:applications)if(a.getOpportunity().getCode().equals(opportunity.getCode()))throw new IllegalArgumentException("Duplicate application");
        Application application=new Application(student,opportunity,today);applications.add(application);return application;
    }
    public long countByStatus(ApplicationStatus status){return applications.stream().filter(a->a.getStatus()==status).count();}
}
