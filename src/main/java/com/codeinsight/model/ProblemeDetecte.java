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
public class ProblemeDetecte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String categorie;

    @Enumerated(EnumType.STRING)
    private Gravite gravite;

    private String fichier;
    private Integer ligne;

    @Column(length = 1000)
    private String message;

    @Lob
    private String explicationIA;

    @ManyToOne(optional = false)
    private Analyse analyse;
}
