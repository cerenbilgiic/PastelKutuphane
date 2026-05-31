package com.example.demo.service;

import com.example.demo.entity.Book;
import com.example.demo.entity.Fine;
import com.example.demo.entity.Loan;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.FineRepository;
import com.example.demo.repository.LoanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class LoanService {

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private FineRepository fineRepository;

    
    @Transactional
    public Loan borrowBook(Loan loan) {
        Book book = loan.getBook();
        if (book.getStock() > 0) {
            book.setStock(book.getStock() - 1); 
            bookRepository.save(book);

            loan.setLoanDate(LocalDate.now()); 
            loan.setDueDate(LocalDate.now().plusDays(15)); 
            loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);
            return loanRepository.save(loan);
        }
        throw new RuntimeException("Stokta bu kitap kalmamış!");
    }

    
    @Transactional
    public void returnBook(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Ödünç kaydı bulunamadı!"));

        loan.setReturnDate(LocalDate.now());
        loan.setStatus(Loan.LoanStatus.İade_Edildi);

        
        Book book = loan.getBook();
        book.setStock(book.getStock() + 1);
        bookRepository.save(book);

        
        boolean alreadyHasFine = fineRepository.findAll().stream()
                .anyMatch(f -> f.getLoan() != null && f.getLoan().getId().equals(loan.getId()));

        if (!alreadyHasFine) {
            
            
            if (loan.getDueDate() != null && LocalDate.now().isAfter(loan.getDueDate())) {
                long gecikenGun = ChronoUnit.DAYS.between(loan.getDueDate(), LocalDate.now());

                if (gecikenGun > 0) {
                    Fine ceza = new Fine();
                    ceza.setLoan(loan);
                    ceza.setUser(loan.getUser());
                    
                    ceza.setAmount(BigDecimal.valueOf(gecikenGun * 10.0));
                    ceza.setPaid(false); 
                    fineRepository.save(ceza);
                }
            }
        }
        loanRepository.save(loan);
    }
}