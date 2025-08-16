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

    public Optional<Email> findEmailByCode(String code){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        Query<Email> q = s.createQuery("from Email where code = :c", Email.class);
        q.setParameter("c", code);
        Optional<Email> res = q.uniqueResultOptional();
        tx.commit();
        return res;
    }

    public List<EmailRecipient> inbox(User user, boolean unreadOnly){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        String hql = "from EmailRecipient er where er.user = :u and er.folder = :f "
                + (unreadOnly ? "and er.state = 'UNREAD' " : "")
                + "order by er.email.createdAt desc";
        Query<EmailRecipient> q = s.createQuery(hql, EmailRecipient.class);
        q.setParameter("u", user);
        q.setParameter("f", EmailRecipient.Folder.INBOX);
        List<EmailRecipient> list = q.list();
        tx.commit();
        return list;
    }

    public List<EmailRecipient> sent(User user){
        Session s = HibernateUtil.getSessionFactory().getCurrentSession();
        Transaction tx = s.getTransaction();
        if(!tx.isActive()) tx.begin();
        String hql = "from EmailRecipient er where er.user = :u and er.folder = :f "
                + "order by er.email.createdAt desc";
        Query<EmailRecipient> q = s.createQuery(hql, EmailRecipient.class);
        q.setParameter("u", user);
        q.setParameter("f", EmailRecipient.Folder.SENT);
        List<EmailRecipient> list = q.list();
        tx.commit();
        return list;
    }
}
