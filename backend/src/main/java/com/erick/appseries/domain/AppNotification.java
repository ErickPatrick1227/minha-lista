package com.erick.appseries.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="notifications")
public class AppNotification {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="title_id") private Title title;
 @Column(nullable=false) private String message;
 @Column(name="dedupe_key",nullable=false) private String dedupeKey;
 @Column(name="is_read",nullable=false) private boolean read;
 @Column(nullable=false,columnDefinition="timestamptz") private Instant createdAt=Instant.now();
 protected AppNotification(){}
 public AppNotification(User user,Title title,String message,String dedupeKey){this.user=user;this.title=title;this.message=message;this.dedupeKey=dedupeKey;}
 public Long getId(){return id;} public Title getTitle(){return title;} public String getMessage(){return message;}
 public String getDedupeKey(){return dedupeKey;} public boolean isRead(){return read;} public void setRead(boolean read){this.read=read;} public Instant getCreatedAt(){return createdAt;}
}
