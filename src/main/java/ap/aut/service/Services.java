package ap.aut.service;

import ap.aut.model.*;
import ap.aut.repository.Repository;
import ap.aut.util.HibernateUtil;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
public class Services {
    private final Repository repo = new Repository();
    private static final Pattern EMAIL_RX = Pattern.compile("^[A-Za-z0-9._%+-]+@milou\\.com$");

    public Optional<User> signup(String name, String email, String password){
        if(name == null || name.trim().isEmpty()) {
            System.out.println("Name is required.");
            return Optional.empty();
        }
        if(email == null || !EMAIL_RX.matcher(email).matches()){
            System.out.println("Email must end with @milou.com");
            return Optional.empty();
        }
        if(password == null || password.length() < 8){
            System.out.println("Password must be at least 8 characters.");
            return Optional.empty();
        }
        if(repo.findUserByEmail(email).isPresent()){
            System.out.println("This email is already taken.");
            return Optional.empty();
        }
        return Optional.of(repo.persist(new User(name.trim(), email.trim().toLowerCase(), password)));
    }

    public Optional<User> login(String email, String password){
        Optional<User> ou = repo.findUserByEmail(ensureDomain(email));
        if(!ou.isPresent()) { System.out.println("No such user."); return Optional.empty(); }
        User u = ou.get();
        if(!u.getPassword().equals(password)) { System.out.println("Wrong password."); return Optional.empty(); }
        return Optional.of(u);
    }

    private String ensureDomain(String e){
        if(e == null) return null;
        if(!e.contains("@")) return e + "@milou.com";
        return e.toLowerCase();
    }

    public String generateCode(){
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        Random r = new Random();
        while(true){
            String c = r.ints(6, 0, chars.length())
                    .mapToObj(i -> String.valueOf(chars.charAt(i)))
                    .collect(Collectors.joining());
            if(!repo.findEmailByCode(c).isPresent()) return c;
        }
    }

    public Email send(User sender, List<String> recipients, String subject, String body){
        String code = generateCode();
        Email email = new Email(code, sender, subject, body);

        for(String re : recipients){
            if(re == null) continue;
            Optional<User> ou = repo.findUserByEmail(ensureDomain(re.trim()));
            if(!ou.isPresent()) continue;
            EmailRecipient rec = new EmailRecipient(ou.get(), EmailRecipient.Folder.INBOX);
            email.addRecipient(rec);
        }

        EmailRecipient sent = new EmailRecipient(sender, EmailRecipient.Folder.SENT);
        email.addRecipient(sent);

        return repo.persist(email);
    }

    public void markRead(User user, Email email){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        EmailRecipient er = s.createQuery(
                        "from EmailRecipient er where er.user = :u and er.email = :e and er.folder = 'INBOX'",
                        EmailRecipient.class)
                .setParameter("u", user)
                .setParameter("e", email)
                .uniqueResultOptional()
                .orElse(null);
        if(er != null){
            er.setState(EmailRecipient.ReadState.READ);
            s.merge(er);
        }
        tx.commit();
    }

    public boolean canRead(User user, Email email){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        Long cnt = s.createQuery(
                        "select count(er) from EmailRecipient er where er.user = :u and er.email = :e",
                        Long.class)
                .setParameter("u", user)
                .setParameter("e", email)
                .uniqueResult();
        tx.commit();
        return cnt != null && cnt.longValue() > 0L;
    }

    public Email reply(User current, String code, String body){
        Optional<Email> oe = repo.findEmailByCode(code);
        if(!oe.isPresent()) { System.out.println("Email not found."); return null; }
        Email original = oe.get();


        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        Optional<EmailRecipient> erOpt = s.createQuery(
                        "from EmailRecipient er where er.user = :u and er.email = :e and er.folder='INBOX'",
                        EmailRecipient.class)
                .setParameter("u", current)
                .setParameter("e", original)
                .uniqueResultOptional();
        tx.commit();

        if(erOpt.isPresent() && erOpt.get().getState() == EmailRecipient.ReadState.UNREAD){
            System.out.println("You must read the email first.");
            return null;
        }


        String subject = prefixOnce(original.getSubject(), "[Re] ");
        return send(current, Arrays.asList(original.getSender().getEmail()), subject, body);
    }

    public Email forward(User current, String code, List<String> recipients){
        Optional<Email> oe = repo.findEmailByCode(code);
        if(!oe.isPresent()) { System.out.println("Email not found."); return null; }
        Email original = oe.get();
        String subject = prefixOnce(original.getSubject(), "[Fw] ");
        return send(current, recipients, subject, original.getBody());
    }

    private String prefixOnce(String subject, String prefix){
        if(subject != null && subject.startsWith(prefix)) return subject;
        return prefix + subject;
    }

    public Repository repo(){ return repo; }
}