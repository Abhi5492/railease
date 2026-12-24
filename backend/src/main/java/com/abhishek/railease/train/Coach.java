package com.abhishek.railease.train;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps to the "coach" table. A coach belongs to one train and has many seats.
 */
@Entity
@Table(name = "coach")
public class Coach {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * MANY coaches belong to ONE train — this is the OWNING side of the relationship,
     * i.e. the side that maps the actual foreign-key column.
     *
     * @JoinColumn(name = "train_id")  → the FK column in the coach table.
     * fetch = LAZY   → don't load the Train from the DB until someone calls getTrain().
     *                  (EAGER would fetch it on every coach load — usually wasteful.)
     * optional = false → the FK is NOT NULL; a coach must have a train.
     */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id")
    private Train train;

    @Column(nullable = false, length = 10)
    private String code;

    // DB column is class_type; Spring Boot's naming strategy would map classType→class_type
    // automatically, but we're explicit here for clarity.
    // STRING = store "AC3", not 1. The column is still VARCHAR, so no migration needed.
    @Enumerated(EnumType.STRING)
    @Column(name = "class_type", nullable = false, length = 20)
    private ClassType classType;

    @OneToMany(mappedBy = "coach", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Seat> seats = new ArrayList<>();

    protected Coach() {
    }

    public Coach(String code, ClassType classType) {
        this.code = code;
        this.classType = classType;
    }

    public void addSeat(Seat seat) {
        seats.add(seat);
        seat.setCoach(this);
    }

    // package-private: only the Train.addCoach() helper should set this
    void setTrain(Train train) {
        this.train = train;
    }

    public Train getTrain() {
        return train;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public ClassType getClassType() {
        return classType;
    }

    public List<Seat> getSeats() {
        return seats;
    }
}
