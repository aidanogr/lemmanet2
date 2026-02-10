package com.lemmanet.client.ui;

import com.lemmanet.client.AppState;
import com.lemmanet.client.Logger;
import com.lemmanet.client.model.Attachment;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.List;

/**
 * Panel for displaying and managing attachments
 * Uses AppState to access attachmentRepository
 */
public class AttachmentPanel {
    private HTMLElement panel;
    private HTMLElement list;
    private String currentNoteId;
    private List<Attachment> attachments;

    public AttachmentPanel() {
        createPanel();
    }

    /**
     * Create the attachment panel
     */
    private void createPanel() {
        Logger.enter("AttachmentPanel", "createPanel");

        // Create panel container
        panel = getElementById("attachment-panel");
        if (panel == null) {
            panel = createElement("div");
            setId(panel, "attachment-panel");

            // Create header
            HTMLElement header = createElement("div");
            addClass(header, "attachment-header");

            HTMLElement title = createElement("div");
            addClass(title, "attachment-title");
            setInnerHTML(title, "Attachments");
            appendChild(header, title);

            HTMLElement uploadBtn = createElement("button");
            addClass(uploadBtn, "attachment-upload-btn");
            setInnerHTML(uploadBtn, "+ Upload");
            addEventListener(uploadBtn, "click", (Event evt) -> handleUpload());
            appendChild(header, uploadBtn);

            appendChild(panel, header);

            // Create list container
            list = createElement("div");
            addClass(list, "attachment-list");
            appendChild(panel, list);

            // Add to editor container (below editor)
            HTMLElement editorContainer = getElementById("editor-container");
            if (editorContainer != null) {
                appendChild(editorContainer, panel);
            }
        } else {
            list = querySelector(panel, ".attachment-list");
        }

        Logger.exit("AttachmentPanel", "createPanel");
    }

    /**
     * Load attachments for a note
     */
    public void loadAttachments(String noteId) {
        Logger.enter("AttachmentPanel", "loadAttachments");
        this.currentNoteId = noteId;

        AppState.attachmentRepository.getAllForNote(noteId,
            attachmentList -> {
                this.attachments = attachmentList;
                render();
            },
            error -> {
                Logger.error("AttachmentPanel", "loadAttachments", "Failed to load: " + error);
            }
        );

        Logger.exit("AttachmentPanel", "loadAttachments");
    }

    /**
     * Render the attachment list
     */
    private void render() {
        Logger.enter("AttachmentPanel", "render");

        // Clear list
        setInnerHTML(list, "");

        if (attachments == null || attachments.isEmpty()) {
            // Hide panel if no attachments
            removeClass(panel, "visible");
        } else {
            // Show panel
            addClass(panel, "visible");

            // Render each attachment
            for (Attachment attachment : attachments) {
                HTMLElement item = createAttachmentItem(attachment);
                appendChild(list, item);
            }
        }

        Logger.exit("AttachmentPanel", "render");
    }

    /**
     * Create an attachment item element
     */
    private HTMLElement createAttachmentItem(Attachment attachment) {
        HTMLElement item = createElement("div");
        addClass(item, "attachment-item");

        // Create preview based on type
        String type = attachment.getType();
        if ("image".equals(type)) {
            HTMLElement img = createElement("img");
            setSrc(img, "data:" + attachment.getMimeType() + ";base64," + attachment.getBlobData());
            appendChild(item, img);
        } else if ("pdf".equals(type)) {
            HTMLElement icon = createElement("div");
            addClass(icon, "attachment-item-icon");
            setInnerHTML(icon, "📄");
            appendChild(item, icon);
        } else if ("iframe".equals(type)) {
            HTMLElement icon = createElement("div");
            addClass(icon, "attachment-item-icon");
            setInnerHTML(icon, "🔗");
            appendChild(item, icon);
        }

        // Add name label
        HTMLElement name = createElement("div");
        addClass(name, "attachment-item-name");
        setInnerHTML(name, attachment.getName());
        appendChild(item, name);

        // Add delete button
        HTMLElement deleteBtn = createElement("button");
        addClass(deleteBtn, "attachment-delete-btn");
        setInnerHTML(deleteBtn, "×");
        addEventListener(deleteBtn, "click", (Event evt) -> {
            evt.stopPropagation();
            handleDelete(attachment);
        });
        appendChild(item, deleteBtn);

        // Click to view
        addEventListener(item, "click", (Event evt) -> handleView(attachment));

        return item;
    }

    /**
     * Handle upload button click
     */
    private void handleUpload() {
        Logger.info("AttachmentPanel", "handleUpload", "Opening file picker");
        // Create file input
        createFileInput((String fileName, String mimeType, String base64Data) -> {
            Attachment attachment = new Attachment();
            attachment.setNoteId(currentNoteId);
            attachment.setName(fileName);
            attachment.setMimeType(mimeType);
            attachment.setBlobData(base64Data);
            attachment.setSize(base64Data.length());

            // Determine type
            if (mimeType.startsWith("image/")) {
                attachment.setType("image");
            } else if ("application/pdf".equals(mimeType)) {
                attachment.setType("pdf");
            } else {
                Window.alert("Unsupported file type. Only images and PDFs are supported.");
                return;
            }

            // Save attachment
            AppState.attachmentRepository.save(attachment,
                () -> {
                    Logger.info("AttachmentPanel", "handleUpload", "Attachment saved");
                    loadAttachments(currentNoteId);
                },
                error -> {
                    Logger.error("AttachmentPanel", "handleUpload", "Failed to save: " + error);
                    Window.alert("Failed to save attachment: " + error);
                }
            );
        });
    }

    /**
     * Handle delete attachment
     */
    private void handleDelete(Attachment attachment) {
        boolean confirmed = Window.confirm("Delete attachment '" + attachment.getName() + "'?");
        if (!confirmed) {
            return;
        }

        AppState.attachmentRepository.delete(attachment.getId(),
            () -> {
                Logger.info("AttachmentPanel", "handleDelete", "Attachment deleted");
                loadAttachments(currentNoteId);
            },
            error -> {
                Logger.error("AttachmentPanel", "handleDelete", "Failed to delete: " + error);
                Window.alert("Failed to delete attachment: " + error);
            }
        );
    }

    /**
     * Handle view attachment
     */
    private void handleView(Attachment attachment) {
        Logger.info("AttachmentPanel", "handleView", "Viewing: " + attachment.getName());

        String type = attachment.getType();
        if ("image".equals(type)) {
            // Open image in new tab
            String dataUrl = "data:" + attachment.getMimeType() + ";base64," + attachment.getBlobData();
            openInNewTab(dataUrl);
        } else if ("pdf".equals(type)) {
            // Open PDF in new tab
            String dataUrl = "data:application/pdf;base64," + attachment.getBlobData();
            openInNewTab(dataUrl);
        }
    }

    // DOM helper methods

    @JSBody(params = {"tag"}, script = "return document.createElement(tag);")
    private static native HTMLElement createElement(String tag);

    @JSBody(params = {"id"}, script = "return document.getElementById(id);")
    private static native HTMLElement getElementById(String id);

    @JSBody(params = {"element", "selector"}, script = "return element.querySelector(selector);")
    private static native HTMLElement querySelector(HTMLElement element, String selector);

    @JSBody(params = {"element", "className"}, script = "element.classList.add(className);")
    private static native void addClass(HTMLElement element, String className);

    @JSBody(params = {"element", "className"}, script = "element.classList.remove(className);")
    private static native void removeClass(HTMLElement element, String className);

    @JSBody(params = {"parent", "child"}, script = "parent.appendChild(child);")
    private static native void appendChild(HTMLElement parent, HTMLElement child);

    @JSBody(params = {"element", "html"}, script = "element.innerHTML = html;")
    private static native void setInnerHTML(HTMLElement element, String html);

    @JSBody(params = {"element", "id"}, script = "element.id = id;")
    private static native void setId(HTMLElement element, String id);

    @JSBody(params = {"element", "src"}, script = "element.src = src;")
    private static native void setSrc(HTMLElement element, String src);

    @JSBody(params = {"element", "event", "handler"}, script = "element.addEventListener(event, handler);")
    private static native void addEventListener(HTMLElement element, String event, org.teavm.jso.dom.events.EventListener<?> handler);

    @JSBody(params = {"url"}, script = "window.open(url, '_blank');")
    private static native void openInNewTab(String url);

    @JSBody(params = {"callback"}, script =
        "var input = document.createElement('input');" +
        "input.type = 'file';" +
        "input.accept = 'image/*,application/pdf';" +
        "input.onchange = function(e) {" +
        "  var file = e.target.files[0];" +
        "  if (!file) return;" +
        "  if (file.size > 10485760) {" +
        "    alert('File size exceeds 10MB limit');" +
        "    return;" +
        "  }" +
        "  var reader = new FileReader();" +
        "  reader.onload = function(evt) {" +
        "    var base64 = evt.target.result.split(',')[1];" +
        "    callback(file.name, file.type, base64);" +
        "  };" +
        "  reader.readAsDataURL(file);" +
        "};" +
        "input.click();")
    private static native void createFileInput(FileUploadCallback callback);

    /**
     * Callback interface for file upload
     */
    @FunctionalInterface
    private interface FileUploadCallback extends org.teavm.jso.JSObject {
        void onFileSelected(String fileName, String mimeType, String base64Data);
    }
}
