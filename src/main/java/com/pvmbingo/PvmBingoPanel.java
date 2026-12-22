package com.pvmbingo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class PvmBingoPanel extends PluginPanel
{
	private static final Color DONE = new Color(0x2E7D32);
	private static final Color OPEN = ColorScheme.DARKER_GRAY_COLOR;

	private final PvmBingoPlugin plugin;
	private final JLabel summary = new JLabel();
	private final JLabel standings = new JLabel();
	private final Map<Integer, JLabel> cells = new HashMap<>();
	private final Map<Integer, JPanel> rows = new HashMap<>();
	private final Map<Integer, JLabel> rowStatus = new HashMap<>();

	PvmBingoPanel(PvmBingoPlugin plugin)
	{
		this.plugin = plugin;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(8, 8, 8, 8));

		JLabel title = new JLabel("PvM Bingo");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setAlignmentX(LEFT_ALIGNMENT);
		add(title);

		summary.setFont(FontManager.getRunescapeSmallFont());
		summary.setAlignmentX(LEFT_ALIGNMENT);
		add(summary);
		add(Box.createVerticalStrut(8));

		JLabel standingsTitle = new JLabel("Standings");
		standingsTitle.setFont(FontManager.getRunescapeBoldFont());
		standingsTitle.setForeground(Color.WHITE);
		standingsTitle.setAlignmentX(LEFT_ALIGNMENT);
		add(standingsTitle);
		standings.setFont(FontManager.getRunescapeSmallFont());
		standings.setAlignmentX(LEFT_ALIGNMENT);
		add(standings);
		add(Box.createVerticalStrut(4));

		JButton sync = new JButton("Refresh standings");
		sync.setAlignmentX(LEFT_ALIGNMENT);
		sync.addActionListener(e -> plugin.requestSync());
		add(sync);
		add(Box.createVerticalStrut(2));

		JButton create = new JButton("Create standings message");
		create.setToolTipText("For the organiser: posts the standings message in the Discord channel of the webhook");
		create.setAlignmentX(LEFT_ALIGNMENT);
		create.addActionListener(e -> createScoreboard());
		add(create);
		add(Box.createVerticalStrut(8));

		// The card itself: 5 x 5 numbers, green when the tile is done.
		JPanel grid = new JPanel(new GridLayout(5, 5, 2, 2));
		grid.setAlignmentX(LEFT_ALIGNMENT);
		for (BingoTile tile : BingoTiles.ALL)
		{
			JLabel cell = new JLabel(String.valueOf(tile.getId()), SwingConstants.CENTER);
			cell.setOpaque(true);
			cell.setFont(FontManager.getRunescapeBoldFont());
			cell.setPreferredSize(new Dimension(38, 30));
			attachMenu(cell, tile);
			cells.put(tile.getId(), cell);
			grid.add(cell);
		}
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
		add(grid);
		add(Box.createVerticalStrut(8));

		for (BingoTile tile : BingoTiles.ALL)
		{
			JPanel row = new JPanel(new BorderLayout(0, 1));
			row.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
			row.setAlignmentX(LEFT_ALIGNMENT);

			JLabel name = new JLabel(tile.getId() + ". " + tile.getName());
			name.setFont(FontManager.getRunescapeSmallFont());
			name.setForeground(Color.WHITE);

			JLabel status = new JLabel();
			status.setFont(FontManager.getRunescapeSmallFont());

			row.add(name, BorderLayout.NORTH);
			row.add(status, BorderLayout.CENTER);
			attachMenu(row, tile);
			rows.put(tile.getId(), row);
			rowStatus.put(tile.getId(), status);
			add(row);
			add(Box.createVerticalStrut(2));
		}

		add(Box.createVerticalStrut(8));
		JButton reset = new JButton("Reset bingo card");
		reset.setAlignmentX(LEFT_ALIGNMENT);
		reset.addActionListener(e ->
		{
			int answer = JOptionPane.showConfirmDialog(this,
				"Clear all 25 tiles and the Giant Mole count for this account?",
				"Reset bingo card", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (answer == JOptionPane.YES_OPTION)
			{
				plugin.resetAll();
			}
		});
		add(reset);

		refresh();
	}

	private void createScoreboard()
	{
		if (!plugin.hasWebhook())
		{
			JOptionPane.showMessageDialog(this, "Paste the Discord webhook URL in the plugin settings first.",
				"PvM Bingo", JOptionPane.WARNING_MESSAGE);
			return;
		}
		if (plugin.hasScoreboard())
		{
			int answer = JOptionPane.showConfirmDialog(this,
				"A standings message is already set. Post a new one and switch to it?",
				"PvM Bingo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
			if (answer != JOptionPane.YES_OPTION)
			{
				return;
			}
		}
		plugin.createScoreboard(id ->
		{
			if (id == null)
			{
				JOptionPane.showMessageDialog(this, "Discord did not accept the message. Check the webhook URL.",
					"PvM Bingo", JOptionPane.ERROR_MESSAGE);
			}
			else
			{
				// A text field, so the id can be selected and copied.
				JOptionPane.showInputDialog(this,
					"Standings message posted. Every player needs the webhook URL and this message ID:",
					"PvM Bingo", JOptionPane.INFORMATION_MESSAGE, null, null, id);
			}
		});
	}

	private void attachMenu(JPanel component, BingoTile tile)
	{
		component.setComponentPopupMenu(menu(tile));
	}

	private void attachMenu(JLabel component, BingoTile tile)
	{
		component.setComponentPopupMenu(menu(tile));
		// A label only shows its popup menu when it listens to the mouse.
		component.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
			}
		});
	}

	private JPopupMenu menu(BingoTile tile)
	{
		JPopupMenu menu = new JPopupMenu();
		JMenuItem mark = new JMenuItem("Mark tile " + tile.getId() + " as completed");
		mark.addActionListener(e -> plugin.markManually(tile));
		JMenuItem reset = new JMenuItem("Reset tile " + tile.getId());
		reset.addActionListener(e -> plugin.resetTile(tile));
		menu.add(mark);
		menu.add(reset);
		return menu;
	}

	void refresh()
	{
		summary.setText(plugin.completedCount() + " / " + BingoTiles.ALL.size() + " tiles completed");
		SimpleDateFormat format = new SimpleDateFormat("d MMM HH:mm");

		if (!plugin.hasScoreboard())
		{
			standings.setText("<html>Not set up. Fill in the webhook URL and the standings message ID in the settings.</html>");
		}
		else if (plugin.getStandings().isEmpty())
		{
			standings.setText("No players yet.");
		}
		else
		{
			StringBuilder html = new StringBuilder("<html>");
			int place = 1;
			for (Map.Entry<String, Set<Integer>> entry : plugin.getStandings())
			{
				boolean me = entry.getKey().equalsIgnoreCase(plugin.getPlayerName());
				int lines = Scoreboard.lines(entry.getValue());
				html.append(me ? "<b>" : "").append(place++).append(". ").append(entry.getKey())
					.append(" - ").append(entry.getValue().size()).append("/").append(BingoTiles.ALL.size())
					.append(lines > 0 ? " (" + lines + (lines == 1 ? " line)" : " lines)") : "")
					.append(me ? "</b>" : "").append("<br>");
			}
			standings.setText(html.append("</html>").toString());
		}

		for (BingoTile tile : BingoTiles.ALL)
		{
			TileProgress done = plugin.getProgress(tile);
			JLabel cell = cells.get(tile.getId());
			JPanel row = rows.get(tile.getId());
			JLabel status = rowStatus.get(tile.getId());

			cell.setBackground(done != null ? DONE : OPEN);
			cell.setForeground(done != null ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR);
			row.setBackground(done != null ? DONE.darker() : OPEN);

			String text;
			if (done != null)
			{
				text = done.getItem() + (done.getSource() != null ? " - " + done.getSource() : "")
					+ " (" + format.format(new Date(done.getTime())) + ")";
				status.setForeground(Color.WHITE);
			}
			else if (tile.getType() == BingoTile.Type.KILL_COUNT)
			{
				text = tile.getGoal() + ": " + plugin.moleProgress() + " / " + PvmBingoPlugin.MOLE_GOAL;
				status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			}
			else
			{
				text = tile.getGoal();
				status.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			}
			status.setText(text);
			String tip = "<html><b>" + tile.getId() + ". " + tile.getName() + "</b><br>" + tile.getGoal()
				+ (done != null ? "<br>Done: " + text : "") + "</html>";
			cell.setToolTipText(tip);
			row.setToolTipText(tip);
		}
		revalidate();
		repaint();
	}
}
