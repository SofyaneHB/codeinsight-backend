package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import com.codeinsight.model.*;
import java.util.List;
import java.util.Optional;

@Stateless
public class ProblemeDetecteDao extends GenericDao<ProblemeDetecte> {

    public ProblemeDetecteDao() {
        super(ProblemeDetecte.class);
    }

}
