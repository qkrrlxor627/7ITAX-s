package com.ssafy.tax7i.export;

import com.ssafy.tax7i.auth.domain.BusinessProfile;
import com.ssafy.tax7i.auth.domain.User;
import com.ssafy.tax7i.auth.repository.BusinessProfileRepository;
import com.ssafy.tax7i.auth.repository.UserRepository;
import com.ssafy.tax7i.bookentry.entity.BookEntry;
import com.ssafy.tax7i.bookentry.entity.EntryType;
import com.ssafy.tax7i.bookentry.repository.AggregateResult;
import com.ssafy.tax7i.bookentry.repository.BookEntryRepository;
import com.ssafy.tax7i.export.service.ExcelExportHelper;
import com.ssafy.tax7i.export.service.IncomeTaxExcelExporter;
import com.ssafy.tax7i.export.service.VatExcelExporter;
import com.ssafy.tax7i.tax.dto.TaxCalculationResult;
import com.ssafy.tax7i.tax.entity.TaxBracket;
import com.ssafy.tax7i.tax.repository.VatReturnRepository;
import com.ssafy.tax7i.tax.service.TaxCalculationEngine;
import com.ssafy.tax7i.tax.service.TaxParameterService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;

/**
 * dev의 IncomeTaxExcelExporter / VatExcelExporter를 실제로 실행하여
 * Excel 파일을 생성하고, 테스트 파일 형식과 일치하는지 검증한다.
 *
 * 생성 파일: C:/tmp/export-verify/
 * 로컬 검증용 — @Disabled 해제 후 수동 실행
 */
@Disabled("로컬 검증용 — 수동 실행")
@ExtendWith(MockitoExtension.class)
class ExportFileVerificationTest {

    private static final Path OUT = Path.of("C:/tmp/export-verify");

    @Mock private BookEntryRepository bookEntryRepository;
    @Mock private UserRepository userRepository;
    @Mock private BusinessProfileRepository businessProfileRepository;
    @Mock private TaxCalculationEngine taxCalculationEngine;
    @Mock private TaxParameterService taxParameterService;
    @Mock private VatReturnRepository vatReturnRepository;

    private ExcelExportHelper helper;
    private IncomeTaxExcelExporter incomeTaxExporter;
    private VatExcelExporter vatExporter;

    private User testUser;
    private BusinessProfile testProfile;

    @BeforeEach
    void setUp() throws Exception {
        Files.createDirectories(OUT);
        helper = new ExcelExportHelper();

        incomeTaxExporter = new IncomeTaxExcelExporter(
                bookEntryRepository, taxCalculationEngine, taxParameterService,
                userRepository, businessProfileRepository, helper);
        vatExporter = new VatExcelExporter(
                bookEntryRepository, userRepository, businessProfileRepository,
                vatReturnRepository, helper);

        testUser = User.builder()
                .ci("ci").di("di").name("박기택")
                .birthDate(LocalDate.of(1995, 3, 15))
                .gender("M").phoneNumber("01012345678").phoneLast4("5678")
                .build();
        testProfile = BusinessProfile.builder()
                .user(testUser)
                .businessRegNumber("123-45-67890")
                .businessName("기택소프트")
                .industryCode("722000")
                .build();
    }

    // ═══════ 종합소득세 Excel ═══════

    @Test
    @DisplayName("GET /api/export/income-tax → 종합소득세 4시트 Excel 생성 검증")
    void verifyIncomeTaxExcel() throws Exception {
        // mock 설정
        given(userRepository.findById(1L)).willReturn(Optional.of(testUser));
        given(businessProfileRepository.findByUserId(1L)).willReturn(Optional.of(testProfile));
        given(bookEntryRepository.safeAggregate(eq(1L), any(), any()))
                .willReturn(new AggregateResult(120_000_000L, 45_000_000L, 3_500_000L, 45_000_000L));
        given(taxParameterService.getWithholdingRate(2025)).willReturn(0.033);

        TaxCalculationResult result = new TaxCalculationResult(
                120_000_000L, 45_000_000L, 75_000_000L, 1_500_000L, 73_500_000L,
                0.24, 11_880_000L, 2_376_000L, 9_504_000L, 3_960_000L, 5_544_000L,
                950_400L, false);
        given(taxCalculationEngine.calculateForUser(eq(1L), eq(2025), anyLong(), any()))
                .willReturn(result);
        given(taxCalculationEngine.computeExpenseAdjustment(eq(1L), eq(2025), anyLong()))
                .willReturn(0L);

        List<Object[]> expenses = List.of(
                new Object[]{"17", "복리후생비", 2_400_000L, 12L},
                new Object[]{"18", "여비교통비", 3_600_000L, 24L},
                new Object[]{"20", "접대비", 5_500_000L, 15L},
                new Object[]{"22", "통신비", 1_800_000L, 8L},
                new Object[]{"23", "수도광열비", 960_000L, 6L},
                new Object[]{"24", "세금과공과", 500_000L, 3L},
                new Object[]{"25", "임차료", 12_000_000L, 12L},
                new Object[]{"26", "지급수수료", 8_000_000L, 6L},
                new Object[]{"29", "운반비", 300_000L, 2L},
                new Object[]{"30", "감가상각비", 2_000_000L, 1L},
                new Object[]{"31", "소모품비", 3_500_000L, 8L},
                new Object[]{"32", "수선비", 500_000L, 2L},
                new Object[]{"34", "차량유지비", 2_400_000L, 10L},
                new Object[]{"36", "도서인쇄비", 1_540_000L, 5L}
        );
        given(bookEntryRepository.sumExpenseByCategoryAndYear(eq(1L), eq(2025))).willReturn(expenses);

        // 간편장부 데이터
        List<BookEntry> entries = buildTestEntries();
        given(bookEntryRepository.findByUserIdAndEntryDateBetween(eq(1L), any(), any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(entries));

        // 실행
        byte[] xlsx = incomeTaxExporter.export(1L, 2025);
        Path file = OUT.resolve("VERIFY_종합소득세_2025.xlsx");
        Files.write(file, xlsx);
        System.out.println("종합소득세 Excel: " + file + " (" + xlsx.length + " bytes)");

        // 검증
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(wb.getNumberOfSheets()).isGreaterThanOrEqualTo(4);

            Sheet s0 = wb.getSheetAt(0);
            assertThat(cellStr(s0, 0, 0)).contains("종합소득세");
            assertThat(cellStr(s0, 5, 2)).isEqualTo("박기택");
            assertThat(cellNum(s0, 12, 2)).isEqualTo(120_000_000.0); // 총수입
            assertThat(cellNum(s0, 20, 2)).isEqualTo(11_880_000.0);  // 산출세액

            Sheet s1 = wb.getSheetAt(1);
            assertThat(cellStr(s1, 0, 0)).contains("필요경비");
            assertThat(cellNum(s1, 5, 3)).isEqualTo(120_000_000.0); // 총수입금액

            Sheet s2 = wb.getSheetAt(2);
            assertThat(cellStr(s2, 0, 0)).contains("소득금액");
            assertThat(cellNum(s2, 5, 3)).isEqualTo(120_000_000.0); // 총수입
            assertThat(cellNum(s2, 6, 3)).isEqualTo(45_000_000.0);  // 필요경비

            // 4번째 시트: 간편장부
            Sheet s3 = wb.getSheetAt(3);
            assertThat(wb.getSheetName(3)).contains("간편장부");

            System.out.println("  ①신고서: " + (s0.getLastRowNum() + 1) + " rows");
            System.out.println("  ②경비명세서: " + (s1.getLastRowNum() + 1) + " rows");
            System.out.println("  ③소득금액계산서: " + (s2.getLastRowNum() + 1) + " rows");
            System.out.println("  ④간편장부: " + (s3.getLastRowNum() + 1) + " rows");
        }
    }

    // ═══════ 부가세 1기 Excel ═══════

    @Test
    @DisplayName("GET /api/export/vat?half=1 → 부가세 1기 3시트 Excel 생성 검증")
    void verifyVat1stHalfExcel() throws Exception {
        given(userRepository.findById(1L)).willReturn(Optional.of(testUser));
        given(businessProfileRepository.findByUserId(1L)).willReturn(Optional.of(testProfile));
        given(vatReturnRepository.findByUserIdAndTaxYearAndTaxPeriod(1L, 2025, 1))
                .willReturn(Optional.empty());

        List<BookEntry> entries = buildVatEntries1stHalf();
        given(bookEntryRepository.findByUserIdAndEntryDateBetween(eq(1L), any(), any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(entries));

        byte[] xlsx = vatExporter.export(1L, 2025, 1);
        Path file = OUT.resolve("VERIFY_부가세_2025_1기.xlsx");
        Files.write(file, xlsx);
        System.out.println("부가세 1기 Excel: " + file + " (" + xlsx.length + " bytes)");

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(3);
            assertThat(wb.getSheetName(0)).contains("부가세");
            assertThat(wb.getSheetName(1)).contains("매출");
            assertThat(wb.getSheetName(2)).contains("매입");

            Sheet s0 = wb.getSheetAt(0);
            assertThat(cellStr(s0, 10, 2)).contains("1기");
            // 매출 공급가액/세액 — mock 데이터 합산 기준
            double salesAmt = cellNum(s0, 16, 3);
            double salesVat = cellNum(s0, 16, 5);
            assertThat(salesAmt).isGreaterThan(0);
            assertThat(salesVat).isGreaterThan(0);
            System.out.println("  매출 공급가액: " + (long) salesAmt + " / 세액: " + (long) salesVat);

            System.out.println("  ①확정신고서: " + (s0.getLastRowNum() + 1) + " rows");
            System.out.println("  ②매출처별: " + (wb.getSheetAt(1).getLastRowNum() + 1) + " rows");
            System.out.println("  ③매입처별: " + (wb.getSheetAt(2).getLastRowNum() + 1) + " rows");
        }
    }

    // ═══════ 부가세 2기 Excel ═══════

    @Test
    @DisplayName("GET /api/export/vat?half=2 → 부가세 2기 3시트 Excel 생성 검증")
    void verifyVat2ndHalfExcel() throws Exception {
        given(userRepository.findById(1L)).willReturn(Optional.of(testUser));
        given(businessProfileRepository.findByUserId(1L)).willReturn(Optional.of(testProfile));
        given(vatReturnRepository.findByUserIdAndTaxYearAndTaxPeriod(1L, 2025, 2))
                .willReturn(Optional.empty());

        List<BookEntry> entries = buildVatEntries2ndHalf();
        given(bookEntryRepository.findByUserIdAndEntryDateBetween(eq(1L), any(), any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(entries));

        byte[] xlsx = vatExporter.export(1L, 2025, 2);
        Path file = OUT.resolve("VERIFY_부가세_2025_2기.xlsx");
        Files.write(file, xlsx);
        System.out.println("부가세 2기 Excel: " + file + " (" + xlsx.length + " bytes)");

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(3);
            Sheet s0 = wb.getSheetAt(0);
            assertThat(cellStr(s0, 10, 2)).contains("2기");
            // 납부세액 — mock 데이터 합산 기준
            double vatPayable = cellNum(s0, 35, 4);
            assertThat(vatPayable).isGreaterThan(0);
            System.out.println("  납부세액: " + (long) vatPayable);

            System.out.println("  ①확정신고서: " + (s0.getLastRowNum() + 1) + " rows");
        }
    }

    // ═══════ 테스트 데이터 빌더 ═══════

    private List<BookEntry> buildTestEntries() {
        List<BookEntry> list = new ArrayList<>();
        list.add(entry(EntryType.INCOME, "2025-01-10", "네이버 외주개발 수입", 8_500_000, 850_000, "40", "프론트엔드 개발"));
        list.add(entry(EntryType.EXPENSE, "2025-01-15", "사무실 월세", 1_000_000, 100_000, "25", "임차료"));
        list.add(entry(EntryType.EXPENSE, "2025-01-20", "KT 인터넷+전화", 55_000, 5_500, "22", "통신비"));
        list.add(entry(EntryType.INCOME, "2025-02-05", "카카오 컨설팅 수입", 5_000_000, 500_000, "40", "API 설계 자문"));
        list.add(entry(EntryType.EXPENSE, "2025-02-10", "AWS 서버 비용", 320_000, 32_000, "22", "통신비"));
        list.add(entry(EntryType.INCOME, "2025-03-05", "SSAFY 프로젝트 수입", 12_000_000, 1_200_000, "40", "백엔드 개발"));
        list.add(entry(EntryType.ASSET, "2025-03-20", "맥북 프로 M4 구매", 3_500_000, 350_000, "50", "업무용 장비"));
        list.add(entry(EntryType.INCOME, "2025-04-01", "토스 백엔드 수입", 9_500_000, 950_000, "40", "Spring Boot 개발"));
        list.add(entry(EntryType.EXPENSE, "2025-04-10", "택시비", 45_000, 4_500, "18", "여비교통비"));
        return list;
    }

    private List<BookEntry> buildVatEntries1stHalf() {
        List<BookEntry> list = new ArrayList<>();
        // 매출 60,000,000 / VAT 6,000,000
        for (int i = 0; i < 45; i++) {
            long amt = (i < 5) ? 3_000_000 : 1_000_000;
            long vat = amt / 10;
            BookEntry e = BookEntry.builder()
                    .userId(1L).entryDate(LocalDate.of(2025, 1 + (i % 6), 1 + (i % 28)))
                    .description("매출 " + (i + 1)).entryType(EntryType.INCOME)
                    .incomeAmount(amt).supplyPrice(amt).vatAmount(vat)
                    .categoryCode("40").categoryName("매출").build();
            e.confirm();
            list.add(e);
        }
        // 매입 25,000,000 / VAT 2,500,000
        for (int i = 0; i < 120; i++) {
            long amt = (i < 20) ? 500_000 : 125_000;
            long vat = amt / 10;
            BookEntry e = BookEntry.builder()
                    .userId(1L).entryDate(LocalDate.of(2025, 1 + (i % 6), 1 + (i % 28)))
                    .description("매입 " + (i + 1)).entryType(EntryType.EXPENSE)
                    .expenseAmount(amt).supplyPrice(amt).vatAmount(vat)
                    .categoryCode("26").categoryName("지급수수료").build();
            e.confirm();
            list.add(e);
        }
        return list;
    }

    private List<BookEntry> buildVatEntries2ndHalf() {
        List<BookEntry> list = new ArrayList<>();
        // 매출 72,000,000 / VAT 7,200,000
        for (int i = 0; i < 52; i++) {
            long amt = (i < 12) ? 2_000_000 : 1_200_000;
            long vat = amt / 10;
            BookEntry e = BookEntry.builder()
                    .userId(1L).entryDate(LocalDate.of(2025, 7 + (i % 6), 1 + (i % 28)))
                    .description("매출 " + (i + 1)).entryType(EntryType.INCOME)
                    .incomeAmount(amt).supplyPrice(amt).vatAmount(vat)
                    .categoryCode("40").categoryName("매출").build();
            e.confirm();
            list.add(e);
        }
        // 매입 30,000,000 / VAT 3,000,000
        for (int i = 0; i < 135; i++) {
            long amt = (i < 30) ? 400_000 : (long) Math.ceil(18_000_000.0 / 105);
            long vat = amt / 10;
            BookEntry e = BookEntry.builder()
                    .userId(1L).entryDate(LocalDate.of(2025, 7 + (i % 6), 1 + (i % 28)))
                    .description("매입 " + (i + 1)).entryType(EntryType.EXPENSE)
                    .expenseAmount(amt).supplyPrice(amt).vatAmount(vat)
                    .categoryCode("26").categoryName("지급수수료").build();
            e.confirm();
            list.add(e);
        }
        return list;
    }

    private BookEntry entry(EntryType type, String date, String desc,
                             long amount, long vat, String catCode, String catName) {
        BookEntry.BookEntryBuilder b = BookEntry.builder()
                .userId(1L).entryDate(LocalDate.parse(date)).description(desc)
                .entryType(type).vatAmount(vat).supplyPrice(amount)
                .categoryCode(catCode).categoryName(catName);
        switch (type) {
            case INCOME -> b.incomeAmount(amount);
            case EXPENSE -> b.expenseAmount(amount);
            case ASSET -> b.fixedAssetAmount(amount);
        }
        BookEntry e = b.build();
        e.confirm();
        return e;
    }

    // ═══════ 셀 읽기 헬퍼 ═══════

    private String cellStr(Sheet s, int row, int col) {
        Row r = s.getRow(row);
        if (r == null) return "";
        Cell c = r.getCell(col);
        if (c == null) return "";
        return switch (c.getCellType()) {
            case STRING -> c.getStringCellValue();
            case NUMERIC -> String.valueOf((long) c.getNumericCellValue());
            default -> "";
        };
    }

    private double cellNum(Sheet s, int row, int col) {
        Row r = s.getRow(row);
        if (r == null) return -1;
        Cell c = r.getCell(col);
        if (c == null) return -1;
        if (c.getCellType() == CellType.NUMERIC) return c.getNumericCellValue();
        return -1;
    }
}
