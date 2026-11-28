package com.hospital.hms.dao;

import com.hospital.hms.model.Bill;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Payment;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface BillingDAO {
    long insert(Bill bill) throws SQLException;
    Optional<Bill> findById(long id) throws SQLException;
    List<BillSummary> search(String query) throws SQLException;
    List<Payment> paymentsForBill(long billId) throws SQLException;
    long recordPayment(long billId, BigDecimal amount, String method, String reference) throws SQLException;
    boolean cancel(long billId) throws SQLException;
    int countPending() throws SQLException;
}
