package com.estimateai.billing.service;

import com.estimateai.billing.domain.CreditTransaction;
import com.estimateai.billing.domain.CreditWallet;
import com.estimateai.billing.repository.CreditTransactionRepository;
import com.estimateai.billing.repository.CreditWalletRepository;
import com.estimateai.common.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreditLedgerService {

    private final CreditWalletRepository wallets;
    private final CreditTransactionRepository transactions;

    public CreditLedgerService(CreditWalletRepository wallets, CreditTransactionRepository transactions) {
        this.wallets = wallets;
        this.transactions = transactions;
    }

    @Transactional
    public int adjust(UUID userId, int delta, String type, String referenceType, UUID referenceId, String notes) {
        CreditWallet wallet = wallets.findByUserIdForUpdate(userId)
                .orElseThrow(() -> ApiException.notFound("Credit wallet"));
        int next = wallet.getBalance() + delta;
        if (next < 0) {
            throw ApiException.badRequest("INSUFFICIENT_CREDITS", "You do not have enough credits.");
        }
        wallet.setBalance(next);
        CreditTransaction tx = new CreditTransaction();
        tx.setWalletId(wallet.getId());
        tx.setUserId(userId);
        tx.setType(type);
        tx.setAmount(delta);
        tx.setBalanceAfter(next);
        tx.setReferenceType(referenceType);
        tx.setReferenceId(referenceId);
        tx.setNotes(notes);
        transactions.save(tx);
        return next;
    }
}
