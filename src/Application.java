import java.time.LocalDate;
public class Application {
    private final Student student;
    private final Opportunity opportunity;
    private final LocalDate submittedOn;
    private ApplicationStatus status;
    public Application(Student student,Opportunity opportunity,LocalDate submittedOn){this.student=student;this.opportunity=opportunity;this.submittedOn=submittedOn;status=ApplicationStatus.SUBMITTED;}
    public Student getStudent(){return student;}
    public Opportunity getOpportunity(){return opportunity;}
    public LocalDate getSubmittedOn(){return submittedOn;}
    public ApplicationStatus getStatus(){return status;}
    public void updateStatus(ApplicationStatus next){
        boolean allowed=(status==ApplicationStatus.SUBMITTED && (next==ApplicationStatus.INTERVIEW||next==ApplicationStatus.OFFER||next==ApplicationStatus.REJECTED)) || (status==ApplicationStatus.INTERVIEW && (next==ApplicationStatus.OFFER||next==ApplicationStatus.REJECTED));
        if(!allowed)throw new IllegalStateException("Invalid status transition: "+status+" -> "+next);
        status=next;
    }
}
