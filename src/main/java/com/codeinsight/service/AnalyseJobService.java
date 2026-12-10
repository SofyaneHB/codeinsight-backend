package com.codeinsight.service;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

@Stateless
public class AnalyseJobService {

    @Inject private AnalyseService analyseService;

    @Asynchronous
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void executer(Long analyseId) {
        analyseService.executer(analyseId);
    }
}
