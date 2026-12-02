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
@Getter
@Setter
@NoArgsConstructor
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String langage = "Java";
    private String cheminStockage;
    private LocalDateTime dateCreation = LocalDateTime.now();

    @ManyToOne(optional = false)
    private Utilisateur utilisateur;

    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL)
    private List<Analyse> analyses = new ArrayList<>();
}
