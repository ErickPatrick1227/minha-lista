package com.erick.appseries.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="custom_lists")
public class CustomList {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(nullable=false) private String name;
 @Column(nullable=false,columnDefinition="timestamptz") private Instant createdAt=Instant.now();
 protected CustomList(){}
 public CustomList(User user,String name){this.user=user;this.name=name;}
 public Long getId(){return id;} public User getUser(){return user;} public String getName(){return name;}
}
