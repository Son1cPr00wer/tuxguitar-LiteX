package app.tuxguitar.app.view.toolbar.main;

/**
 * Main toolbar
 *
 * content is fully defined by configuration. Main toolBar is made of 3 different areas:
 * left, center, right
 *
 * Content of each area is defined by configuration. One configuration is a list of Strings
 * Each String refers to a specific TGMainToolBarItem instance
 *
 * The content of the toolBar is built programmatically. Each area contains 0 to n instances
 * of TGMainToolBarSection.
 * There are different classes inheriting TGMainToolBarSection, because not all items can fit
 * in the same UI object.
 *
 * Each tool item is created inside its own toolBar, and all of them are arranged by a
 * TGMainToolBarFlowLayout: when the window is made narrower, the items which don't fit
 * anymore are wrapped onto a new line, one by one, the same way the application main menu
 * (File/Edit/View/...) behaves.
 */

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.app.system.config.TGConfigKeys;
import app.tuxguitar.app.system.config.TGConfigManager;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.toolbar.model.TGToolBarModel;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.toolbar.UIToolBar;
import app.tuxguitar.ui.widget.UIControl;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.ui.widget.UIWindow;
import app.tuxguitar.util.TGContext;
import app.tuxguitar.util.singleton.TGSingletonFactory;
import app.tuxguitar.util.singleton.TGSingletonUtil;

public class TGMainToolBar extends TGToolBarModel {

	private UIPanel panel;
	private TGMainToolBarFlowLayout toolBarLayout;
	public static final Integer LEFT_AREA = 0;
	public static final Integer CENTER_AREA = 1;
	public static final Integer RIGHT_AREA = 2;
	public static final Integer[] AREAS = new Integer[] {LEFT_AREA, CENTER_AREA, RIGHT_AREA};
	public static final String[] AREA_NAMES = new String[] {"toolbar.main.left", "toolbar.main.center", "toolbar.main.right"};
	private TGMainToolBarConfig config;

	private TGMainToolBar(TGContext context) {
		super(context);
		String toolBarName = TGConfigManager.getInstance(context).getStringValue(TGConfigKeys.MAIN_TOOLBAR_NAME);
		TGMainToolBarConfigManager configMgr = new TGMainToolBarConfigManager();
		this.config = configMgr.getConfig(toolBarName);
		if (this.config == null) {
			this.config = configMgr.getDefaultConfig();
		}
	}

	public void createToolBar(UIWindow parentWindow, boolean visible) {
		UIFactory uiFactory = TGApplication.getInstance(this.getContext()).getFactory();
		this.panel = uiFactory.createPanel(parentWindow, false);
		this.panel.setVisible(visible);
		this.toolBarLayout = new TGMainToolBarFlowLayout();
		this.panel.setLayout(this.toolBarLayout);
		this.layout();
	}

	public void layout() {
		this.clearSections();
		for (UIControl control: this.panel.getChildren()) {
			control.dispose();
		}

		UIWindow parentWindow = (UIWindow)this.panel.getParent();
		UIFactory uiFactory = TGApplication.getInstance(this.getContext()).getFactory();
		TGMainToolBarFlowLayout mainToolBarLayout = this.toolBarLayout;
		if (mainToolBarLayout == null) {
			mainToolBarLayout = new TGMainToolBarFlowLayout();
			this.toolBarLayout = mainToolBarLayout;
			this.panel.setLayout(mainToolBarLayout);
		}
		mainToolBarLayout.clearControls();
		mainToolBarLayout.set(UITableLayout.MARGIN, 0f);
		TGMainToolBarConfigMap configMap = new TGMainToolBarConfigMap();

		for (int area : new int[] { LEFT_AREA, CENTER_AREA, RIGHT_AREA }) {
			List<UIControl> areaControls = new ArrayList<UIControl>();

			for (String toolBarItemName : this.config.getAreaContent(area)) {
				TGMainToolBarItemConfig toolBarItemConfig = configMap.getToolBarItemConfig(toolBarItemName);
				if (toolBarItemConfig == null) {
					System.out.printf("toolBarItem name not found (ignored): " + toolBarItemName + "\n");
					continue;
				}

				// one section (=> one UI control) per tool item, so that each item can be
				// wrapped onto a new line independently from the others
				TGMainToolBarSection section = this.createSection(uiFactory, parentWindow, toolBarItemConfig);
				if (section == null) {
					continue;
				}
				section.addToolBarItem(toolBarItemConfig);
				this.createSection(mainToolBarLayout, section);
				areaControls.addAll(section.getControls());
			}

			this.layoutControls(mainToolBarLayout, area, areaControls);
		}
		this.panel.layout();
	}

	public TGMainToolBarConfig getConfig() {
		return this.config;
	}

	public void setConfig(TGMainToolBarConfig config) {
		this.config = config;
	}

	private TGMainToolBarSection createSection(UIFactory uiFactory, UIWindow parentWindow, TGMainToolBarItemConfig toolBarItemConfig) {
		int sectionType = toolBarItemConfig.getSectionType();
		if (sectionType == TGMainToolBarSection.TYPE_GENERIC) {
			return new TGMainToolBarSectionGeneric(getContext(), this.panel, parentWindow);
		}
		if (sectionType == TGMainToolBarSection.TYPE_TOOLITEMS) {
			// a dedicated toolBar for each item: the flow layout can then wrap every single
			// item, since a SWT toolBar always reports a single line height on Windows
			UIToolBar toolBar = uiFactory.createHorizontalToolBar(this.panel);
			return new TGMainToolBarSectionToolItems(getContext(), toolBar);
		}
		if (toolBarItemConfig.getType() == TGMainToolBarItem.TEMPO_INDICATOR) {
			return new TGMainToolBarSectionTempo(getContext(), this.panel);
		}
		return null;
	}

	private void createSection(UITableLayout layout, TGMainToolBarSection section) {
		section.loadIcons();
		section.loadProperties();
		section.setLayoutProperties(layout);
		this.addSection(section);
	}

	/**
	 * The controls are simply added to the flow layout: the layout itself decides where
	 * each of them is placed, and wraps them (onto a new line) when they don't fit.
	 */
	private void layoutControls(TGMainToolBarFlowLayout mainToolBarLayout, int area, List<UIControl> controls) {
		mainToolBarLayout.addControls(area, controls);
	}

	public UIPanel getControl() {
		return this.panel;
	}

	public static TGMainToolBar getInstance(TGContext context) {
		return TGSingletonUtil.getInstance(context, TGMainToolBar.class.getName(),
				new TGSingletonFactory<TGMainToolBar>() {
					public TGMainToolBar createInstance(TGContext context) {
						return new TGMainToolBar(context);
					}
				});
	}
}
