package tn.fst.participantservice;

import jakarta.persistence.*;
import tn.fst.shared.dto.Tache;

@Entity
@Table(name = "participants")
public class Participant {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false)
  public String nom;

  @Column(nullable = false)
  public String prenom;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public Tache tache;
}
