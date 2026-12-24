package com.abhishek.railease.train;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Price for one class of travel between two stops (identified by route sequence).
 * Money is BigDecimal in Java and NUMERIC(10,2) in Postgres — never double.
 */
@Entity
@Table(name = "fare")
public class Fare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id")
    private Train train;

    @Enumerated(EnumType.STRING)
    @Column(name = "class_type", nullable = false, length = 20)
    private ClassType classType;

    @Column(name = "from_sequence", nullable = false)
    private int fromSequence;

    @Column(name = "to_sequence", nullable = false)
    private int toSequence;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    protected Fare() {
    }

    public Fare(Train train, ClassType classType, int fromSequence, int toSequence, BigDecimal amount) {
        this.train = train;
        this.classType = classType;
        this.fromSequence = fromSequence;
        this.toSequence = toSequence;
        this.amount = amount;
    }

    public Long getId() {
        return id;
    }

    /** getTrain().getId() on a lazy proxy returns the FK without a query. */
    public Train getTrain() {
        return train;
    }

    public ClassType getClassType() {
        return classType;
    }

    public int getFromSequence() {
        return fromSequence;
    }

    public int getToSequence() {
        return toSequence;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
