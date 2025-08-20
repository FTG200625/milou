package ap.aut;

import ap.aut.model.*;
import ap.aut.service.Services;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final Services services = new Services();
    private static final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        System.out.println("Milou Mail - Console");
        while(true){
            System.out.print("[L]ogin, [S]ign up, [Q]uit: ");
            String choice = sc.nextLine().trim().toUpperCase(Locale.ROOT);
            switch (choice){
                case "L":
                    loginFlow();
                    break;
                case "S":
                    signupFlow();
                    break;
                case "Q":
                    System.out.println("Bye!");
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    static void signupFlow(){
        System.out.println("== Sign up ==");
        System.out.print("Name: "); String name = sc.nextLine();
        System.out.print("Email (@milou.com): "); String email = sc.nextLine();
        System.out.print("Password (>=8): "); String password = sc.nextLine();
        Optional<User> u = services.signup(name, email, password);
        if(u.isPresent()){
            System.out.println("Your new account is created.");
            System.out.println("Go ahead and login!");
        }
    }

    static void loginFlow(){
        System.out.println("== Login ==");
        System.out.print("Email (username or full): ");
        String email = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();
        Optional<User> ou = services.login(email, password);
        if(ou.isPresent()){
            home(ou.get());
        }
    }

    static void home(User user){
        System.out.println("Welcome back, " + user.getName() + "!");

        showUnread(user);

        while(true){
           // List<EmailRecipient> unread = services.repo().inbox(user, true);
            //System.out.println("Unread Emails: " + unread.size());
            System.out.println("[S]end, [V]iew, [R]eply, [F]orward, [O]ut:");
            String c = sc.nextLine().trim().toUpperCase(Locale.ROOT);
            switch (c){
                case "S":
                    sendFlow(user);
                    break;
                case "V":
                    viewFlow(user);
                    break;
                case "R":
                    replyFlow(user);
                    break;
                case "F":
                    forwardFlow(user);
                    break;
                case "O":
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    static void sendFlow(User user){
        System.out.println("== Send ==");
        System.out.print("Recipient(s) (comma separated): ");
        List<String> recipients = Arrays.asList(sc.nextLine().split(","))
                .stream().map(String::trim).filter(s->!s.isEmpty()).collect(Collectors.toList());
        System.out.print("Subject: "); String subject = sc.nextLine();
        System.out.println("Body (end with a single '.' on its own line):");
        String body = readMultilineBody();

        Email email = services.send(user, recipients, subject, body);
        if (email == null) {
            return;
        }
        System.out.println("Successfully sent your email.");
        System.out.println("Code: " + email.getCode());
    }

    static String readMultilineBody(){
        StringBuilder sb = new StringBuilder();
        while(true){
            String line = sc.nextLine();
            if(line.equals(".")) break;
            sb.append(line).append(System.lineSeparator());
        }
        return sb.toString().trim();
    }

    static void viewFlow(User user){
        System.out.println("== View ==");
        System.out.print("[A]ll, [U]nread, [S]ent, Read by [C]ode: ");
        String c = sc.nextLine().trim().toUpperCase(Locale.ROOT);
        switch (c){
            case "A":
                listInbox(user, false);
                break;
            case "U":
                listInbox(user, true);
                break;
            case "S":
                listSent(user);
                break;
            case "C":
                readByCode(user);
                break;
            default:
                System.out.println("Invalid choice.");
        }
    }

    static void listInbox(User user, boolean unreadOnly){
        List<EmailRecipient> list = services.repo().inbox(user, unreadOnly);
        if(unreadOnly) System.out.println("Unread Emails:");
        else System.out.println("All Emails:");
        for(EmailRecipient er : list){
            Email e = er.getEmail();
            System.out.printf("+ %s - %s (%s)%n", e.getSender().getEmail(), e.getSubject(), e.getCode());
        }
    }

    static void listSent(User user){
        List<EmailRecipient> list = services.repo().sent(user);
        System.out.println("Sent Emails:");
        for(EmailRecipient er : list){
            Email e = er.getEmail();
            String recs = e.getRecipients().stream()
                    .filter(rr -> rr.getFolder()== EmailRecipient.Folder.INBOX)
                    .map(rr -> rr.getUser().getEmail())
                    .collect(Collectors.joining(", "));
            System.out.printf("+ %s - %s (%s)%n", recs, e.getSubject(), e.getCode());
        }
    }

    static void readByCode(User user){
        System.out.print("Code: ");
        String code = sc.nextLine().trim();

        Optional<Email> oe = services.findReadableEmailByCode(user, code);

        if(!oe.isPresent()){
            System.out.println("Not found."); return;
        }

        Email e = oe.get();

        System.out.println("Recipient(s): " + e.getRecipients().stream()
                .filter(rr -> rr.getFolder()== EmailRecipient.Folder.INBOX)
                .map(rr -> rr.getUser().getEmail())
                .collect(Collectors.joining(", ")));
        System.out.println("Subject: " + e.getSubject());
        System.out.println("Date: " + e.getCreatedAt().format(fmt));
        System.out.println();
        System.out.println(e.getBody());
        services.markRead(user, e);
    }

    static void replyFlow(User user){
        System.out.print("Code: ");
        String code = sc.nextLine().trim();
        System.out.println("Body (end with a single '.' on its own line):");
        String body = readMultilineBody();
        Email e = services.reply(user, code, body);
        if(e != null){
            System.out.println("Successfully sent your reply to email " + code + ".");
            System.out.println("Code: " + e.getCode());
        }
    }

    static void forwardFlow(User user){
        System.out.print("Code: ");
        String code = sc.nextLine().trim();
        System.out.print("Recipient(s) (comma separated): ");
        List<String> recipients = Arrays.asList(sc.nextLine().split(","))
                .stream().map(String::trim).filter(s->!s.isEmpty()).collect(Collectors.toList());
        Email e = services.forward(user, code, recipients);
        if(e != null){
            System.out.println("Successfully forwarded your email.");
            System.out.println("Code: " + e.getCode());
        }
    }
    private static void showUnread(User user){
        List<EmailRecipient> unread = services.repo().inbox(user, true);
        System.out.println("Unread Emails:");
        System.out.println(unread.size() + " unread emails:");
        for(EmailRecipient er : unread){
            Email e = er.getEmail();
            System.out.printf("+ %s - %s (%s)%n",
                    e.getSender().getEmail(),
                    e.getSubject(),
                    e.getCode());
        }
    }

}
