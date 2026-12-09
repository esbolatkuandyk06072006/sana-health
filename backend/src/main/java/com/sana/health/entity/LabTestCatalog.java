package com.sana.health.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "lab_test_catalog", indexes = {
    @Index(name = "idx_lab_cat", columnList = "category")
})
public class LabTestCatalog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 32)
    private String category; // BLOOD, URINE, STOOL, SALIVA, DIAGNOSTICS

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false)
    private int price;

    @Column(nullable = false, length = 80)
    private String turnaroundTime;

    @Column(nullable = false, length = 800)
    private String preparation;

    @Column(length = 600)
    private String description;

    public LabTestCatalog() {}

    public LabTestCatalog(String code, String category, String name, int price,
                          String turnaroundTime, String preparation, String description) {
        this.code = code;
        this.category = category;
        this.name = name;
        this.price = price;
        this.turnaroundTime = turnaroundTime;
        this.preparation = preparation;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public String getTurnaroundTime() { return turnaroundTime; }
    public void setTurnaroundTime(String turnaroundTime) { this.turnaroundTime = turnaroundTime; }

    public String getPreparation() { return preparation; }
    public void setPreparation(String preparation) { this.preparation = preparation; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
