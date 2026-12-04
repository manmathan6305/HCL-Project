package com.hcl.vms.core.validation;

import com.hcl.vms.core.exception.VisitorImportException;
import com.hcl.vms.core.model.Visitor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitorBatchReaderTest {

    @Test
    void shouldReadValidCsvAndCloseReader() throws Exception {
        AtomicBoolean closed = new AtomicBoolean(false);
        String csv = """
                id,fullName,email,phone,company,governmentIdNumber
                1,Meera Rao,meera@partner.com,9876543210,PartnerCo,ID123456
                2,Kiran Das,kiran@vendor.com,9123456789,VendorCo,PASS9876
                """;

        Reader trackingReader = new StringReader(csv) {
            @Override
            public void close() {
                closed.set(true);
                super.close();
            }
        };

        VisitorBatchReader batchReader = new VisitorBatchReader();
        List<Visitor> visitors = batchReader.readAll(trackingReader);

        assertEquals(2, visitors.size());
        assertEquals("Meera Rao", visitors.get(0).getFullName());
        assertTrue(closed.get());
    }

    @Test
    void shouldWrapMalformedRowWithLineNumberAndCause() {
        String badCsv = """
                id,fullName,email,phone,company,governmentIdNumber
                1,Meera Rao,invalid-email,9876543210,PartnerCo,ID123456
                """;

        VisitorBatchReader batchReader = new VisitorBatchReader();
        VisitorImportException ex = assertThrows(
                VisitorImportException.class,
                () -> batchReader.readAll(new StringReader(badCsv)));

        assertEquals("VMS-IMPORT-422", ex.getErrorCode());
        assertEquals(2, ex.getLineNumber());
        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
    }

    @Test
    void shouldWrapIoExceptionWithoutSwallowingAndCloseStream() {
        AtomicBoolean closed = new AtomicBoolean(false);
        Reader failingReader = new Reader() {
            @Override
            public int read(char[] cbuf, int off, int len) throws IOException {
                throw new IOException("Simulated disk read error");
            }

            @Override
            public void close() {
                closed.set(true);
            }
        };

        VisitorBatchReader batchReader = new VisitorBatchReader();
        VisitorImportException ex = assertThrows(
                VisitorImportException.class,
                () -> batchReader.readAll(failingReader));

        assertInstanceOf(IOException.class, ex.getCause());
        assertTrue(closed.get());
    }
}
