package ru.ytkab0bp.slicebeam.fragment;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.app.AlertDialog;

import androidx.core.widget.NestedScrollView;

import java.util.List;

import ru.ytkab0bp.slicebeam.R;
import ru.ytkab0bp.slicebeam.navigation.Fragment;
import ru.ytkab0bp.slicebeam.theme.ThemesRepo;
import ru.ytkab0bp.slicebeam.utils.PrinterFleetManager;
import ru.ytkab0bp.slicebeam.utils.PrintQueueManager;
import ru.ytkab0bp.slicebeam.utils.ViewUtils;

public class FleetFragment extends Fragment {
    private LinearLayout contentLayout;
    private NestedScrollView scrollView;

    @Override
    public View onCreateView(Context ctx) {
        FrameLayout root = new FrameLayout(ctx);
        scrollView = new NestedScrollView(ctx);
        contentLayout = new LinearLayout(ctx);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setPadding(ViewUtils.dp(16), ViewUtils.dp(16), ViewUtils.dp(16), ViewUtils.dp(16));

        scrollView.addView(contentLayout, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scrollView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        refreshView();

        return root;
    }

    private void refreshView() {
        if (contentLayout == null) return;
        contentLayout.removeAllViews();

        Context ctx = getContext();

        // Printers Section
        TextView printersTitle = new TextView(ctx);
        printersTitle.setText(R.string.SlotFleet);
        printersTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 24);
        printersTitle.setTypeface(ViewUtils.getTypeface(ViewUtils.ROBOTO_MEDIUM));
        printersTitle.setTextColor(ThemesRepo.getColor(android.R.attr.textColorPrimary));
        contentLayout.addView(printersTitle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        List<PrinterFleetManager.Printer> printers = PrinterFleetManager.getPrinters();
        for (PrinterFleetManager.Printer p : printers) {
            TextView pt = new TextView(ctx);
            pt.setText(p.name + " (" + p.ipOrUrl + ")\n" + p.loadedFilamentColor + " " + p.loadedFilamentType + " @ " + p.nozzleSize + "mm");
            pt.setTextColor(ThemesRepo.getColor(android.R.attr.textColorPrimary));
            pt.setPadding(0, ViewUtils.dp(8), 0, ViewUtils.dp(8));
            contentLayout.addView(pt);
        }

        Button addPrinterBtn = new Button(ctx);
        addPrinterBtn.setText(R.string.FleetAddPrinter);
        addPrinterBtn.setOnClickListener(v -> showAddPrinterDialog());
        contentLayout.addView(addPrinterBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Queue Section
        TextView queueTitle = new TextView(ctx);
        queueTitle.setText("Print Queue");
        queueTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        queueTitle.setTypeface(ViewUtils.getTypeface(ViewUtils.ROBOTO_MEDIUM));
        queueTitle.setTextColor(ThemesRepo.getColor(android.R.attr.textColorPrimary));
        queueTitle.setPadding(0, ViewUtils.dp(24), 0, 0);
        contentLayout.addView(queueTitle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        List<PrintQueueManager.QueueItem> queue = PrintQueueManager.getQueue();
        if (queue.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("Queue is empty");
            empty.setTextColor(ThemesRepo.getColor(android.R.attr.textColorSecondary));
            contentLayout.addView(empty);
        } else {
            for (PrintQueueManager.QueueItem item : queue) {
                TextView qt = new TextView(ctx);
                String priorityStr = item.priority == 2 ? "High" : (item.priority == 0 ? "Low" : "Normal");
                qt.setText("Priority: " + priorityStr + " | Status: " + item.status + "\nRequires: " + item.requiredFilamentColor + " " + item.requiredFilamentType + " @ " + item.requiredNozzleSize + "mm");
                qt.setTextColor(ThemesRepo.getColor(android.R.attr.textColorPrimary));
                qt.setPadding(0, ViewUtils.dp(8), 0, ViewUtils.dp(8));
                qt.setOnClickListener(v -> showEditQueueDialog(item));
                contentLayout.addView(qt);
            }
        }
    }


    private void showEditQueueDialog(PrintQueueManager.QueueItem item) {
        Context ctx = getContext();
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle("Edit Job");

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(ViewUtils.dp(20), ViewUtils.dp(20), ViewUtils.dp(20), ViewUtils.dp(20));

        final EditText priorityInput = new EditText(ctx);
        priorityInput.setHint("Priority (0=Low, 1=Normal, 2=High)");
        priorityInput.setText(String.valueOf(item.priority));
        priorityInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(priorityInput);

        final EditText nozzleInput = new EditText(ctx);
        nozzleInput.setHint(R.string.FleetNozzleSize);
        nozzleInput.setText(item.requiredNozzleSize);
        layout.addView(nozzleInput);

        final EditText typeInput = new EditText(ctx);
        typeInput.setHint(R.string.FleetFilamentType);
        typeInput.setText(item.requiredFilamentType);
        layout.addView(typeInput);

        final EditText colorInput = new EditText(ctx);
        colorInput.setHint(R.string.FleetFilamentColor);
        colorInput.setText(item.requiredFilamentColor);
        layout.addView(colorInput);

        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            try {
                item.priority = Integer.parseInt(priorityInput.getText().toString());
            } catch (NumberFormatException ignored) {}
            item.requiredNozzleSize = nozzleInput.getText().toString();
            item.requiredFilamentType = typeInput.getText().toString();
            item.requiredFilamentColor = colorInput.getText().toString();

            List<PrintQueueManager.QueueItem> queue = PrintQueueManager.getQueue();
            for (PrintQueueManager.QueueItem qi : queue) {
                if (qi.id.equals(item.id)) {
                    qi.priority = item.priority;
                    qi.requiredNozzleSize = item.requiredNozzleSize;
                    qi.requiredFilamentType = item.requiredFilamentType;
                    qi.requiredFilamentColor = item.requiredFilamentColor;
                    break;
                }
            }
            PrintQueueManager.saveQueue(queue);
            refreshView();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.setNeutralButton("Delete", (dialog, which) -> {
            List<PrintQueueManager.QueueItem> queue = PrintQueueManager.getQueue();
            for (int i = 0; i < queue.size(); i++) {
                if (queue.get(i).id.equals(item.id)) {
                    queue.remove(i);
                    break;
                }
            }
            PrintQueueManager.saveQueue(queue);
            refreshView();
        });

        builder.show();
    }

    private void showAddPrinterDialog() {
        Context ctx = getContext();
        AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle(R.string.FleetAddPrinter);

        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(ViewUtils.dp(20), ViewUtils.dp(20), ViewUtils.dp(20), ViewUtils.dp(20));

        final EditText nameInput = new EditText(ctx);
        nameInput.setHint(R.string.FleetPrinterName);
        layout.addView(nameInput);

        final EditText ipInput = new EditText(ctx);
        ipInput.setHint(R.string.FleetPrinterIP);
        ipInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        layout.addView(ipInput);

        final EditText nozzleInput = new EditText(ctx);
        nozzleInput.setHint(R.string.FleetNozzleSize);
        nozzleInput.setText("0.4");
        layout.addView(nozzleInput);

        final EditText typeInput = new EditText(ctx);
        typeInput.setHint(R.string.FleetFilamentType);
        typeInput.setText("PLA");
        layout.addView(typeInput);

        final EditText colorInput = new EditText(ctx);
        colorInput.setHint(R.string.FleetFilamentColor);
        layout.addView(colorInput);

        TextView note = new TextView(ctx);
        note.setText(R.string.FleetLANModeNote);
        note.setTextColor(ThemesRepo.getColor(android.R.attr.textColorSecondary));
        layout.addView(note);

        builder.setView(layout);

        builder.setPositiveButton("Add", (dialog, which) -> {
            PrinterFleetManager.Printer p = new PrinterFleetManager.Printer(
                String.valueOf(System.currentTimeMillis()),
                ipInput.getText().toString(),
                nameInput.getText().toString(),
                nozzleInput.getText().toString(),
                typeInput.getText().toString(),
                colorInput.getText().toString()
            );
            PrinterFleetManager.addPrinter(p);
            refreshView();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    @Override
    public void onApplyTheme() {
        if (scrollView != null) {
            scrollView.setBackgroundColor(ThemesRepo.getColor(android.R.attr.windowBackground));
            refreshView();
        }
    }
}
