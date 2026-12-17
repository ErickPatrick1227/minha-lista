package com.erick.appseries.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="custom_list_items")
public class CustomListItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="list_id",nullable=false) private CustomList list;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="title_id",nullable=false) private Title title;
 @Column(nullable=false,columnDefinition="timestamptz") private Instant createdAt=Instant.now();
 protected CustomListItem(){}
 public CustomListItem(CustomList list,Title title){this.list=list;this.title=title;}
 public Long getId(){return id;} public CustomList getList(){return list;} public Title getTitle(){return title;}
}
