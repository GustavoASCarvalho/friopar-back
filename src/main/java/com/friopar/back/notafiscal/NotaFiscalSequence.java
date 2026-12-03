package com.friopar.back.notafiscal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "nota_fiscal_sequence")
public class NotaFiscalSequence {

    @Id
    private int serie;

    @Column(name = "next_number")
    private int nextNumber;

    protected NotaFiscalSequence() {}

    public NotaFiscalSequence(int serie, int nextNumber) {
        this.serie = serie;
        this.nextNumber = nextNumber;
    }

    public int getSerie() {
        return serie;
    }

    public int getNextNumber() {
        return nextNumber;
    }

    /** Returns the number to use for this note, then advances the sequence. */
    public int consumeNext() {
        int number = nextNumber;
        nextNumber += 1;
        return number;
    }
}
