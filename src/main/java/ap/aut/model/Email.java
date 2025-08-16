package ap.aut.model;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="emails", indexes = @Index(columnList = "code", unique = true))
public class Email {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 16)
    private String code; // کُد یکتا

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User sender;

    @Column(nullable = false)
    private String subject;

    @Lob
    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "email", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<EmailRecipient> recipients = new HashSet<>();

    public Email() {}

    public Email(String code, User sender, String subject, String body) {
        this.code = code;
        this.sender = sender;
        this.subject = subject;
        this.body = body;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public User getSender() { return sender; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Set<EmailRecipient> getRecipients() { return recipients; }

    public void addRecipient(EmailRecipient er){
        recipients.add(er);
        er.setEmail(this);
    }
}
