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
public class Rapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String pdfUrl;
    private String qrCode;
    private LocalDateTime dateCreation = LocalDateTime.now();

    @OneToOne(optional = false)
    private Analyse analyse;
}
