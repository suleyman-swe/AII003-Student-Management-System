import java.time.LocalDate;
public class Opportunity {
    private final String code,title,organization;
    private final double minimumGpa;
    private final boolean visaSponsorship;
    private final LocalDate deadline;
    public Opportunity(String code,String title,String organization,double minimumGpa,boolean visaSponsorship,LocalDate deadline){
        if(minimumGpa<0||minimumGpa>4)throw new IllegalArgumentException("Minimum GPA must be 0..4");
        this.code=code;this.title=title;this.organization=organization;this.minimumGpa=minimumGpa;this.visaSponsorship=visaSponsorship;this.deadline=deadline;
    }
    public String getCode(){return code;}
    public String getTitle(){return title;}
    public String getOrganization(){return organization;}
    public double getMinimumGpa(){return minimumGpa;}
    public boolean offersVisaSponsorship(){return visaSponsorship;}
    public LocalDate getDeadline(){return deadline;}
}
