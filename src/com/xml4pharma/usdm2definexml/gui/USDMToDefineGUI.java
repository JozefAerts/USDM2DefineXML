package com.xml4pharma.usdm2definexml.gui;

import java.awt.Desktop;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.log4j.Logger;

import com.xml4pharma.usdmdefinexml.usdmreaders.USDMActivitiesReader;
import com.xml4pharma.usdmdefinexml.utils.LogAppender;
import com.xml4pharma.usdmdefinexml.utils.Properties;

// TODO: read properties.dat for API-key, or have field for copy-paste into it

/** GUI for USDM2DefineXML  */
public class USDMToDefineGUI implements ActionListener {
	
	private JPanel mainPanel;
	private GridBagConstraints gbc;
	private JLabel usdmFileLabel;
	private JLabel defineFileLabel;
	private JTextField usdmFileTextField;
	private JTextField defineXMLTextField;
	private JButton browseUSDMFileButton;
	private JButton browseDefineXMLButton;
	private JCheckBox generateHTMLCheckBox;
	private JCheckBox showGeneratedHTMLCheckox;
	private JCheckBox generateSDTMETLMappingScripts;
	private String[] sdtmigVersions = {"3-4","3-3","3-2"};
	private String[] cdiscCTVersions = {"2026-09-25","2026-03-27","2025-09-26","2025-03-28"};
	private JComboBox<String> sdtmigVersionComboBox;
	private JComboBox<String> cdiscCTVersionComboBox;
	private JLabel sdtmigVersionLabel;
	private JLabel cdiscCTVersionLabel;
	private JButton startButton;
	private int textFieldWidth = 50;
	private JFrame frame;
	// files
	private File usdmFile;
	private File defineXMLFile;
	// case API-key is not provided in the "properties.dat" file
	private JLabel apiKeyLabel;
	private JTextField apiKeyTextField;
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	// private Properties props = Properties.getInstance();
	private Properties props;
	
	public USDMToDefineGUI() {
		LogAppender appender = new LogAppender(logger);
		appender.createLogAppendersIfNeeded();
		props = Properties.getInstance();  // do AFTER LogAppender as the latter reads the properties.dat file
		//
		mainPanel = new JPanel();
		mainPanel.setLayout(new GridBagLayout());
		gbc = new GridBagConstraints();
		// initializations GUI element
		usdmFileLabel = new JLabel("USDM input file:");
		defineFileLabel = new JLabel("define.xml output file:");
		usdmFileTextField = new JTextField(textFieldWidth);
		defineXMLTextField = new JTextField(textFieldWidth);
		browseUSDMFileButton = new JButton("Browse ...");
		browseDefineXMLButton = new JButton("Browse ...");
		generateHTMLCheckBox= new JCheckBox("Also generate a define.html");
		showGeneratedHTMLCheckox = new JCheckBox("Show the generated HTML View in browser");
		generateSDTMETLMappingScripts = new JCheckBox("Add SDTM-ETL mapping scripts to the define.xml");
		generateSDTMETLMappingScripts.setEnabled(false);
		generateSDTMETLMappingScripts.setToolTipText("TO COME!");
		sdtmigVersionComboBox = new JComboBox<String>(sdtmigVersions);
		cdiscCTVersionComboBox = new JComboBox<String>(cdiscCTVersions);
		sdtmigVersionComboBox.setSelectedIndex(0);
		cdiscCTVersionComboBox.setSelectedIndex(0);
		sdtmigVersionLabel = new JLabel("SDTM-IG Version: ");
		cdiscCTVersionLabel = new JLabel("CDISC-CT Version: ");
		startButton = new JButton("Start");
		// laying out
		gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 1;
		gbc.insets = new Insets(5,5,5,5);
		mainPanel.add(usdmFileLabel, gbc);
		gbc.gridy++;  // next row
		mainPanel.add(usdmFileTextField, gbc);
		gbc.gridx++;
		mainPanel.add(browseUSDMFileButton, gbc);
		gbc.gridx = 0; gbc.gridy++;  // next row
		mainPanel.add(defineFileLabel, gbc);
		gbc.gridx = 0; gbc.gridy++;  // next row
		mainPanel.add(defineXMLTextField, gbc);
		gbc.gridx++;
		mainPanel.add(browseDefineXMLButton, gbc);
		gbc.gridx = 0; gbc.gridy++;  // next row
		gbc.gridwidth = 2;
		JPanel htmlPanel = new JPanel();
		htmlPanel.add(generateHTMLCheckBox);
		htmlPanel.add(showGeneratedHTMLCheckox);
		//mainPanel.add(generateHTMLCheckBox, gbc);
		mainPanel.add(htmlPanel, gbc);
		gbc.gridx = 0; gbc.gridy++;  // next row
		mainPanel.add(generateSDTMETLMappingScripts, gbc);
		// SDTM-IG Version and CDISC-CT Version in a separate panel
		JPanel standardVersionsPanel = new JPanel();
		standardVersionsPanel.add(sdtmigVersionLabel);
		standardVersionsPanel.add(sdtmigVersionComboBox);
		standardVersionsPanel.add(cdiscCTVersionLabel);
		standardVersionsPanel.add(cdiscCTVersionComboBox);
		gbc.gridx = 0; gbc.gridy++;
		mainPanel.add(standardVersionsPanel, gbc);
		// action listener
		generateHTMLCheckBox.addActionListener(this);
		browseUSDMFileButton.addActionListener(this);
		browseDefineXMLButton.addActionListener(this);
		startButton.addActionListener(this);
		// case no API key is provided in the "properties.dat" file
		if(props.getApiKey() == null || props.getApiKey().trim().length() == 0) {
			apiKeyLabel = new JLabel("CDISC-Library API key:");
			apiKeyTextField = new JTextField(textFieldWidth);
			gbc.gridwidth = 2;
			gbc.gridx = 0; gbc.gridy++;  // next row
			mainPanel.add(apiKeyLabel, gbc);
			gbc.gridx = 0; gbc.gridy++;  // next row
			mainPanel.add(apiKeyTextField, gbc);
		}
		// center "start" button
		gbc.gridx = 0; gbc.gridy++; gbc.gridwidth = 2;
		mainPanel.add(startButton, gbc);
		// initial settings for checkboxes
		showGeneratedHTMLCheckox.setEnabled(false);
		
		// add it to a JFrame
		frame = new JFrame();
		frame.add(mainPanel);
		frame.setTitle("USDM study design to define.xml");
		frame.pack();
		frame.setVisible(true);
		
	}
	
	/** Actions */
	@Override
	public void actionPerformed(ActionEvent e) {
		// System.out.println("e = " + e.getSource());
		if(e.getSource() == generateHTMLCheckBox) {
			showGeneratedHTMLCheckox.setSelected(false);
			showGeneratedHTMLCheckox.setEnabled(generateHTMLCheckBox.isSelected());
		}
		if(e.getSource() == browseUSDMFileButton) {
			//System.out.println("browsing for USDM file");
			JFileChooser chooser;
			if(props.getLastUsedInputDirectory() == null) {
				chooser = new JFileChooser();
			} else {
				chooser = new JFileChooser(props.getLastUsedInputDirectory());
			}
			FileNameExtensionFilter xmlfilter = new FileNameExtensionFilter(
			     "json files (*.json)", "json");
			chooser.setDialogTitle("Open USDM file");
			// set selected filter
			chooser.setFileFilter(xmlfilter);
			int returnVal = chooser.showOpenDialog(new JFrame());
		    if(returnVal == JFileChooser.APPROVE_OPTION) {
		      usdmFile = chooser.getSelectedFile();
		      usdmFileTextField.setText(usdmFile.getAbsolutePath());
		      props.setLastUsedInputDirectory(usdmFile.getParent());
		    }
		} else if(e.getSource() == browseDefineXMLButton) {
			JFileChooser chooser = new JFileChooser();
			FileNameExtensionFilter xmlfilter = new FileNameExtensionFilter(
			     "xml files (*.xml)", "xml");
			chooser.setDialogTitle("Set define.xml file");
			// set selected filter
			chooser.setFileFilter(xmlfilter);
			int returnVal = chooser.showOpenDialog(new JFrame());
		    if(returnVal == JFileChooser.APPROVE_OPTION) {
		      defineXMLFile = chooser.getSelectedFile();
		      defineXMLTextField.setText(defineXMLFile.getAbsolutePath());
		    }
		} else if(e.getSource() == startButton) {
			defineXMLFile = new File(defineXMLTextField.getText().trim());
			usdmFile = new File(usdmFileTextField.getText().trim());
			if(apiKeyTextField != null) {
				// try to get it from the textfield
				if(apiKeyTextField.getText().trim().length() > 0) {
					props.setApiKey(apiKeyTextField.getText().trim());
				} else {
					String message = "No CDISC-Library API-key has been provided!";
					JOptionPane.showMessageDialog(new JFrame(), message, "Warning", JOptionPane.WARNING_MESSAGE);
					return;  // do nothing
				}
			}
			logger.debug("usdmFile = " + usdmFile);
			if(usdmFile == null || usdmFileTextField.getText().trim().length() == 0) {
				String message = "No USDM json file has been provided!";
				JOptionPane.showMessageDialog(new JFrame(), message, "Warning", JOptionPane.WARNING_MESSAGE);
				return;  // do nothing
			} else if(usdmFile.exists() == false) {
				String message = "USDM json does not exist!";
				JOptionPane.showMessageDialog(new JFrame(), message, "Warning", JOptionPane.WARNING_MESSAGE);
				return;  // do nothing
			} else if(defineXMLFile == null || defineXMLTextField.getText().trim().length() == 0) {
				String message = "<html>No define.xml file location has been provided.<br/>"
						+ "A define.xml file with the same name, extended with '_define.xml',<br/>"
						+ "will be generated in the same folder as the USDM input file." 
						+ "</html>";
				JOptionPane.showMessageDialog(new JFrame(), message, "Warning", JOptionPane.WARNING_MESSAGE);
				// we will continue anyway
				String inputDirectory = usdmFile.getParent();
				String inputUsdmFileName = usdmFile.getName();
				String alternativeDefineFileName = inputDirectory + File.separator + inputUsdmFileName.replace(".json", "_define.xml");
				defineXMLFile = new File(alternativeDefineFileName);
				logger.info("As no path for a define.xml has been generated, it will be generated as = " + alternativeDefineFileName);
			}
			// standard versions
			props.setSdtmigVersion((String) sdtmigVersionComboBox.getSelectedItem());
			props.setSdtmctVersion((String) cdiscCTVersionComboBox.getSelectedItem());
			USDMActivitiesReader reader = new USDMActivitiesReader(usdmFile);
			if(defineXMLFile != null) reader.setDefineXMLFile(defineXMLFile);
			// now start
			reader.retrieveUSDMInformation();
			// generate HTML
			if(generateHTMLCheckBox.isSelected()) {
				File htmlFile = new File(defineXMLFile.getAbsolutePath().replace(".xml",".html"));
				File xsltFile = new File("xslt/define2-1.xsl");
				TransformerFactory factory = TransformerFactory.newInstance();
		        // Transform the XML document
		        try {
		        	Transformer transformer = factory.newTransformer(new StreamSource(xsltFile));
					transformer.transform(
					        new StreamSource(defineXMLFile),
					        new StreamResult(htmlFile));
					logger.info("HTML file generated: " + htmlFile.getAbsolutePath());
				} catch (TransformerException e1) {
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
		        // 2026-12-10: show the HTML in browser
		        if(showGeneratedHTMLCheckox.isSelected()) {
		        	try {
						Desktop.getDesktop().browse(htmlFile.toURI());
					} catch (IOException e1) {
						logger.warn("define.html cannot be displayed in default browser!");
					}
		        }
			}
			
		}
		
	}

	public static void main(String[] args) {
		USDMToDefineGUI gui = new USDMToDefineGUI();

	}

	

}
