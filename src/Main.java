import java.time.LocalDate;
public class Main {
    public static void main(String[] args){
        Student researcher=new ResearchStudent("RS-101","Alex Morgan",3.72,"AI-assisted algorithms");
        InternshipStudent intern=new InternshipStudent("IS-202","Taylor Reed",3.40,true);
        intern.addSkill("Java");intern.addSkill("Python");
        StudentPortfolio portfolio=new StudentPortfolio(intern);
        portfolio.assignMentor(new Mentor("Dr. Rivera","Software Engineering"));
        Opportunity funded=new Opportunity("INT-01","Software Engineering Intern","Northstar Labs",3.00,true,LocalDate.of(2027,3,1));
        Opportunity noVisa=new Opportunity("INT-02","Research Assistant","Coastal Institute",3.20,false,LocalDate.of(2027,3,1));
        System.out.println("STUDENTPATH | DESIGN TO CODE DEMO");
        System.out.println(researcher.getProfile());
        System.out.println(intern.getProfile());
        System.out.println("Skills: "+intern.getSkills());
        System.out.println("Mentor: "+portfolio.getMentor().getName());
        Application application=portfolio.apply(funded,LocalDate.of(2026,11,24));
        System.out.println("Created: "+application.getOpportunity().getTitle()+" -> "+application.getStatus());
        application.updateStatus(ApplicationStatus.INTERVIEW);
        System.out.println("Updated: "+application.getStatus());
        try{portfolio.apply(noVisa,LocalDate.of(2026,11,24));}catch(IllegalArgumentException e){System.out.println("Blocked: "+e.getMessage());}
        try{portfolio.apply(funded,LocalDate.of(2026,11,24));}catch(IllegalArgumentException e){System.out.println("Blocked: "+e.getMessage());}
        System.out.println("Interview applications: "+portfolio.countByStatus(ApplicationStatus.INTERVIEW));
    }
}
