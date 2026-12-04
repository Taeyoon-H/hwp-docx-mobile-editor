package io.github.taeyoonh.editor.ios;

import org.robovm.apple.uikit.*;
import io.github.haetae8554.mobileeditor.core.DocumentFile;
import java.io.IOException;

final class ParagraphController extends UIViewController {
    private final DocumentFile doc;
    private final int index;
    private UITextView field;
    ParagraphController(DocumentFile doc,int index) { this.doc=doc; this.index=index; }

    @Override public void viewDidLoad() {
        super.viewDidLoad();
        setTitle((index+1)+" / "+doc.size());
        getNavigationItem().setRightBarButtonItem(new UIBarButtonItem("적용",UIBarButtonItemStyle.Done,v->apply()));
        UIView view=getView();
        view.setBackgroundColor(UIColor.systemBackground());
        field=new UITextView();
        field.setFont(UIFont.getPreferredFont(UIFontTextStyle.Body));
        field.setText(doc.text(index));
        field.setTranslatesAutoresizingMaskIntoConstraints(false);
        view.addSubview(field);
        UILayoutGuide safe=view.getSafeAreaLayoutGuide();
        field.getTopAnchor().equalTo(safe.getTopAnchor(),8).setActive(true);
        field.getLeftAnchor().equalTo(safe.getLeftAnchor(),14).setActive(true);
        field.getRightAnchor().equalTo(safe.getRightAnchor(),-14).setActive(true);
        field.getBottomAnchor().equalTo(view.getKeyboardLayoutGuide().getTopAnchor()).setActive(true);
        field.becomeFirstResponder();
    }
    private void apply() {
        try {
            doc.edit(index,field.getText().replaceAll("[\\r\\n\\t]+"," "));
            getNavigationController().popViewController(true);
        } catch(IOException e) { LibraryController.alert(this,"문단 길이와 입력 문자를 확인하세요."); }
    }
}
