package report;

import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

public final class HoaDonPrinter {
	private HoaDonPrinter() {
	}

	public static PageFormat taoPageFormat(PrinterJob printerJob) {
		Paper paper = new Paper();
		double width = 595.28;
		double height = 841.89;
		double margin = 36;
		paper.setSize(width, height);
		paper.setImageableArea(margin, margin, width - margin * 2, height - margin * 2);
		PageFormat pageFormat = printerJob.defaultPage();
		pageFormat.setOrientation(PageFormat.PORTRAIT);
		pageFormat.setPaper(paper);
		return pageFormat;
	}

	public static boolean in(HoaDonIn hoaDon, HoaDonPrintable printable) throws PrinterException {
		PrinterJob printerJob = PrinterJob.getPrinterJob();
		printerJob.setJobName("Hóa đơn " + hoaDon.getMaHoaDon());
		PageFormat pageFormat = taoPageFormat(printerJob);
		printerJob.setPrintable(printable, pageFormat);
		if (!printerJob.printDialog()) {
			return false;
		}
		printerJob.print();
		return true;
	}
}
