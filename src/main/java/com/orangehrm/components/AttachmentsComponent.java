package com.orangehrm.components;

import com.orangehrm.base.BasePage;
import com.orangehrm.models.AttachmentRow;
import com.orangehrm.utils.XPathUtils;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Attachments section at the bottom of an employee's details tabs: a table of files and an Add Attachment form that
 * opens in place of the Add button.
 */
public class AttachmentsComponent extends BasePage {

    private static final String SECTION = "//div[" + XPathUtils.hasClass("orangehrm-attachment") + "]";

    private final By addButton = By.xpath(SECTION + "//button[normalize-space()='Add']");
    private final By fileInput = By.xpath(SECTION + "//input[@type='file']");
    private final By commentInput = By.xpath(SECTION + fieldGroup("Comment") + "//textarea");
    private final By saveButton = By.xpath(SECTION + "//button[@type='submit']");
    private final By recordCount = By.xpath(SECTION + "//div[" + XPathUtils.hasClass("orangehrm-horizontal-padding")
            + "]/span[" + XPathUtils.hasClass("oxd-text--span") + "]");
    private final By headers = By.xpath(SECTION + "//div[@role='columnheader']");

    public AttachmentsComponent(WebDriver driver) {
        super(driver);
    }

    /**
     * Adds the file with a comment and waits until the table lists it.
     */
    @Step("Attach {file} with comment '{comment}'")
    public AttachmentsComponent add(Path file, String comment) {
        String fileName = file.getFileName().toString();
        click(addButton);
        // The file input is hidden behind a styled button, so the path is sent without waiting for it to be visible.
        wait.until(driver -> !driver.findElements(fileInput).isEmpty());
        driver.findElement(fileInput).sendKeys(file.toString());
        type(commentInput, comment);
        click(saveButton);
        waitForVisible(row(fileName));
        return this;
    }

    public List<AttachmentRow> getAttachments() {
        waitForVisible(recordCount);
        waitForSpinnerToDisappear();
        List<String> fileNames = column("File Name");
        List<String> descriptions = column("Description");
        List<String> types = column("Type");
        return IntStream.range(0, fileNames.size())
                .mapToObj(i -> new AttachmentRow(fileNames.get(i), descriptions.get(i), types.get(i)))
                .toList();
    }

    /**
     * Clicks the download icon in the row of the file. The browser saves the file to its download folder.
     */
    @Step("Download attachment '{fileName}'")
    public void download(String fileName) {
        click(By.xpath(rowPath(fileName) + "//button[i[" + XPathUtils.hasClass("bi-download") + "]]"));
    }

    private List<String> column(String header) {
        int index = getTexts(headers).indexOf(header);
        if (index < 0) {
            throw new IllegalArgumentException("Column '" + header + "' not found. Columns: " + getTexts(headers));
        }
        return getTexts(By.xpath(SECTION + "//div[" + XPathUtils.hasClass("oxd-table-card") + "]//div[@role='cell']["
                + (index + 1) + "]"));
    }

    private By row(String fileName) {
        return By.xpath(rowPath(fileName));
    }

    private static String rowPath(String fileName) {
        return SECTION + "//div[" + XPathUtils.hasClass("oxd-table-card") + "]//div[@role='row'][div[@role='cell']"
                + "[normalize-space()=" + XPathUtils.literal(fileName) + "]]";
    }
}
