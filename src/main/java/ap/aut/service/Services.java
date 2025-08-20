package ap.aut.service;

import ap.aut.model.*;
import ap.aut.repository.Repository;
import ap.aut.util.HibernateUtil;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.*;
import java.util.stream.Collectors;
public class Services {
    private final Repository repo = new Repository();
    
    public Optional<User> signup(String name, String email, String password){
        if(name == null || name.trim().isEmpty()) {
            System.out.println("Name is required.");
            return Optional.empty();
        }

        if (!email.endsWith("@milou.com")) {
            email = email + "@milou.com";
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
        final String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        final Random r = new Random();
        int length = 6;

        for(int attempt = 0; attempt < 50; attempt++){
            String c = r.ints(length, 0, chars.length())
                    .mapToObj(i -> String.valueOf(chars.charAt(i)))
                    .collect(Collectors.joining());
            if(!repo.existsEmailCode(c)) return c;

            if ((attempt + 1) % 20 == 0) length++;
        }

        while(true){
            String c = r.ints(length + 1, 0, chars.length())
                    .mapToObj(i -> String.valueOf(chars.charAt(i)))
                    .collect(Collectors.joining());
            if(!repo.existsEmailCode(c)) return c;
        }
    }

    public Email send(User sender, List<String> recipients, String subject, String body){
        if (recipients == null || recipients.isEmpty()){
            System.out.println("Please enter at least one recipient.");
            return null;
        }

        java.util.Set<String> uniq = new java.util.LinkedHashSet<>();
        for (String r : recipients){
            if (r != null && !r.trim().isEmpty()){
                uniq.add(ensureDomain(r.trim()));
            }
        }

        java.util.List<User> resolved = new java.util.ArrayList<>();
        java.util.List<String> missing  = new java.util.ArrayList<>();

        for (String email : uniq){
            java.util.Optional<User> ou = repo.findUserByEmail(email);
            if (ou.isPresent()) resolved.add(ou.get());
            else missing.add(email);
        }


        if (!missing.isEmpty()){
            System.out.println("These recipients do not exist: " + String.join(", ", missing));
            System.out.println("Message was not sent.");
            return null;
        }

        if (resolved.isEmpty()){
            System.out.println("No valid recipients. Message was not sent.");
            return null;
        }

        String code = generateCode();
        Email email = new Email(code, sender, subject, body);

        for (User u : resolved){
            EmailRecipient rec = new EmailRecipient(u, EmailRecipient.Folder.INBOX);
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

       /* Optional<EmailView> ov = readEmailByCode(current, code);
        if(!ov.isPresent()){
            System.out.println("Email not found.");
            return null;
        }*/

        org.hibernate.Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        org.hibernate.Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();


        EmailRecipient er = s.createQuery(
                        "select er " +
                                "from EmailRecipient er " +
                                "join fetch er.email e " +
                                "join fetch e.sender sdr " +
                                "left join fetch e.recipients r " +
                                "left join fetch r.user ru " +
                                "where er.user = :u and e.code = :c", EmailRecipient.class)
                .setParameter("u", current)
                .setParameter("c", code)
                .uniqueResult();

        if(er == null){
            tx.commit();
            System.out.println("Email not found.");
            return null;
        }

        if(er.getFolder() == EmailRecipient.Folder.INBOX &&
                er.getState()  == EmailRecipient.ReadState.UNREAD){
            tx.commit();
            System.out.println("You must read the email first.");
            return null;
        }

        Email original = er.getEmail();

        java.util.Set<String> toAll = new java.util.LinkedHashSet<>();
        toAll.add(original.getSender().getEmail());
        for(EmailRecipient rr : original.getRecipients()){
            if (rr.getFolder() == EmailRecipient.Folder.INBOX) {
                toAll.add(rr.getUser().getEmail());
            }
        }

        toAll.remove(current.getEmail());

        tx.commit();

        if (toAll.isEmpty()){
            System.out.println("No valid recipients for reply-all.");
            return null;
        }

        String subject = original.getSubject();
        if(subject == null) subject = "";
        if(!subject.startsWith("[Re] ")) subject = "[Re] " + subject;

        return send(current, new java.util.ArrayList<>(toAll), subject, body);
    }


    public Email forward(User current, String code, List<String> recipients){
        Optional<Email> oe = findReadableEmailByCode(current, code);
        if(!oe.isPresent()) { System.out.println("Email not found."); return null; }
        Email original = oe.get();
        String subject = prefixOnce(original.getSubject(), "[Fw] ");
        return send(current, recipients, subject, original.getBody());
    }

    private String prefixOnce(String subject, String prefix){
        if(subject != null && subject.startsWith(prefix)) return subject;
        return prefix + subject;
    }

    public Optional<Email> findReadableEmailByCode(User current, String code){
        Optional<Email> oe = repo.findEmailByCodeForUser(current, code);
        if(!oe.isPresent()) return Optional.empty();

        Email e = oe.get();
        if(!repo.userParticipatesInEmail(current, e)) {
            return Optional.empty();
        }
        return oe;
    }


    public Repository repo(){ return repo; }
}
