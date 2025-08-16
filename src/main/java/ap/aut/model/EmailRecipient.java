package ap.aut.model;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="email_recipients",
        indexes = {@Index(columnList = "user_id"), @Index(columnList = "email_id")})
public class EmailRecipient {
    public enum Folder { INBOX, SENT }
    public enum ReadState { UNREAD, READ }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Email email;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Folder folder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReadState state = ReadState.UNREAD;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public EmailRecipient() {}

    public EmailRecipient(User user, Folder folder) {
        this.user = user;
        this.folder = folder;
    }

    public Long getId() { return id; }
    public Email getEmail() { return email; }
    public User getUser() { return user; }
    public Folder getFolder() { return folder; }
    public ReadState getState() { return state; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setEmail(Email email) { this.email = email; }
    public void setUser(User user) { this.user = user; }
    public void setFolder(Folder folder) { this.folder = folder; }
    public void setState(ReadState state) { this.state = state; }
}

