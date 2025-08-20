package ap.aut.repository;

import ap.aut.model.*;
import ap.aut.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.*;

public class Repository {
    public <T> T persist(T entity){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        s.persist(entity);
        tx.commit();
        return entity;
    }

    public <T> T merge(T entity){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        T e = (T) s.merge(entity);
        tx.commit();
        return e;
    }

    public Optional<User> findUserByEmail(String email){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        Query<User> q = s.createQuery("from User where email = :e", User.class);
        q.setParameter("e", email);
        Optional<User> res = q.uniqueResultOptional();
        tx.commit();
        return res;
    }

  /*  public Optional<Email> findEmailByCode(String code){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        String hql =
                "select distinct e " +
                        "from Email e " +
                        "join fetch e.sender s " +
                        "left join fetch e.recipients r " +
                        "left join fetch r.user ru " +
                        "where e.code = :c";

        Email e = s.createQuery(hql, Email.class)
                .setParameter("c", code)
                .uniqueResult();
        tx.commit();
        return Optional.ofNullable(e);
    }*/

    public List<EmailRecipient> inbox(User user, boolean unreadOnly){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();

        String hql =
                "select er " +
                        "from EmailRecipient er " +
                        "join fetch er.email e " +
                        "join fetch e.sender s " +
                        "where er.user = :u and er.folder = :f " +
                        (unreadOnly ? "and er.state = 'UNREAD' " : "") +
                        "order by e.createdAt desc";

        List<EmailRecipient> list = s.createQuery(hql, EmailRecipient.class)
                .setParameter("u", user)
                .setParameter("f", EmailRecipient.Folder.INBOX)
                .list();

        tx.commit();
        return list;
    }

    public List<EmailRecipient> sent(User user){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();

        String hql =
                "select distinct er " +
                        "from EmailRecipient er " +
                        "join fetch er.email e " +
                        "join fetch e.sender sdr " +
                        "left join fetch e.recipients r " +
                        "left join fetch r.user ru " +
                        "where er.user = :u and er.folder = :f " +
                        "order by e.createdAt desc";

        List<EmailRecipient> list = s.createQuery(hql, EmailRecipient.class)
                .setParameter("u", user)
                .setParameter("f", EmailRecipient.Folder.SENT)
                .list();

        tx.commit();
        return list;
    }

    public Optional<Email> findEmailByCodeForUser(User user, String code){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();

        String hql =
                "select distinct e " +
                        "from Email e " +
                        "join fetch e.sender s " +
                        "left join fetch e.recipients r " +
                        "left join fetch r.user ru " +
                        "where e.code = :c " +
                        "and exists (" +
                        "   select 1 from EmailRecipient er " +
                        "   where er.email = e and er.user = :u" +
                        ")";

        Email e = s.createQuery(hql, Email.class)
                .setParameter("c", code)
                .setParameter("u", user)
                .uniqueResult();

        tx.commit();
        return Optional.ofNullable(e);
    }

    public boolean existsEmailCode(String code){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();

        Long cnt = s.createQuery("select count(e) from Email e where e.code = :c", Long.class)
                .setParameter("c", code)
                .uniqueResult();

        tx.commit();
        return cnt != null && cnt.longValue() > 0L;
    }

    public boolean userParticipatesInEmail(User user, Email email){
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
        return cnt != null && cnt > 0;
    }

}
