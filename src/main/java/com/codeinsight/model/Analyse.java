package com.codeinsight.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.codeinsight.model.enums.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analyses")
@Getter
@Setter
@NoArgsConstructor
public class Analyse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "share_token", unique = true, length = 64)
    private String shareToken;

    private LocalDateTime dateAnalyse = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    private StatusAnalyse statut = StatusAnalyse.EN_ATTENTE;

    private Double scoreGlobal;

    @Lob
    private String syntheseIA;

    @ManyToOne(optional = false)
    private Projet projet;

    @OneToMany(mappedBy = "analyse", cascade = CascadeType.ALL)
    private List<ProblemeDetecte> problemes = new ArrayList<>();

    @OneToOne(mappedBy = "analyse", cascade = CascadeType.ALL)
    private Rapport rapport;
}
