package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import com.codeinsight.model.*;
import java.util.List;
import java.util.Optional;

@Stateless
public class RapportDao extends GenericDao<Rapport> {

    public RapportDao() {
        super(Rapport.class);
    }

}
