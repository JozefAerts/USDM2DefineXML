package com.xml4pharma.usdmdefinexml.define;

import java.io.File;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.apache.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.xml4pharma.usdm2definexml.cdisclibrary.BasicCDISCLibraryClient;
import com.xml4pharma.usdmdefinexml.utils.DOMPrinter;
import com.xml4pharma.usdmdefinexml.utils.Properties;

import net.sf.saxon.s9api.DocumentBuilder;


/** A class that takes the domain name and generate the XML to generate/populate a define.xml.
 * It uses CDISC Library queries and XSLT to transform the CDISC-Library-XML to define-XML  */

public class Domain2DefineXMLCDISCLibrary {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	private TransformerFactory transformerFactory = TransformerFactory.newInstance();
    private Transformer transformer;
    private BasicCDISCLibraryClient client;
    private Properties props;
    private File xsltFile = new File("xslt/CDISCLibraryToDefineXMLNoNS.xsl");
    
    //private String sdtmDomain;  // the domain for which the XML for define.xml will be generated
    private HashMap<String,String> sdtmDomainDefClassMap; 
    // 2026-09-22
    private ArrayList<String> templateCodeListOIDs = new ArrayList<String>();
    // variables for which we want to add a ValueList (instead or in addition to a CodeList)
    private ArrayList<String> distinctVariablesForValueList;
    // 2026-10-14: keep track of ItemDef-OIDs for avoiding duplicates
    private ArrayList<String> uniqueItemDefOIDs = new ArrayList<String>();
    // XPath stuff
    private XPath xpath;
    private String xpathExpression;
    
    /** Constructor */
    public Domain2DefineXMLCDISCLibrary() {
    	//this.sdtmDomain = sdtmDomain;
    	props = Properties.getInstance();
    	// set up some stuff
    	// props = Properties.getInstance();
    	client = new BasicCDISCLibraryClient();
    	xpath = XPathFactory.newInstance().newXPath();
    }
    
    public String domainToDefineXML(String sdtmDomain) {
    	String xml = null;
    	String query = "/mdr/sdtmig/" + props.getSdtmigVersion() + "/datasets/" + sdtmDomain;
    	xml = client.getCDISCLibraryXML(query);
    	if(xml == null) return null;
    	logger.info("CDISC-Library xml = \n" + xml);
    	// we need to transform using XSLT
    	//String rawDefineXML = null;
    	System.setProperty("javax.xml.transform.TransformerFactory", "net.sf.saxon.TransformerFactoryImpl");
    	try {
			transformer = transformerFactory.newTransformer(new StreamSource(xsltFile));
			transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
			transformer.setOutputProperty(OutputKeys.INDENT, "yes");
			transformer.setParameter("CDISCMODEL", "SDTMIG");
			transformer.setParameter("DEFCLASS", "Findings");
			if(props != null) transformer.setParameter("DEFCLASS", sdtmDomainDefClassMap.get(sdtmDomain));
			transformer.setParameter("USEDOMAINPREFIXFORITEMOID", "false");  // will e.g. lead to DS.DSDECOD when set to 'true'
			transformer.setParameter("ITEMDEFOIDPREFIX", props.getItemOIDPrefix());
			// 2026-10-19
			if(props.isGenerateSDTMETLMappingScripts() == true) {
				logger.debug("StudyID for prefix for ItemGroupDef = " + props.getStudyId());
				transformer.setParameter("STUDYIDITEMGROUPDEF", props.getStudyId());
			}
			//
			StringWriter sw = new StringWriter();
			transformer.transform(new StreamSource(new StringReader(xml)), new StreamResult(sw));
			xml = sw.toString();
			// ONLY FOR TESTING
			String rawDefineXMLForTesting = "<ODM>" + xml + "</ODM>";
			logger.info("rawDefineXMLForTesting in domainToDefineXML = " + rawDefineXMLForTesting);
			// Add def:Standard to ItemGroupDef and replace CodeListRef with ValueListRef when appropriate
			Document domainDoc = null;
			try {
				domainDoc = xmlStringToDocument("<ODM>" + xml + "</ODM>");  // addition of ODM element needed to be well-formed
			} catch (Exception e) {
				e.printStackTrace();
			}
			// 2026-10-14: remove duplicate ItemDefs
			xpathExpression = "//ItemDef";
			NodeList itemDefNodes = null;
			try {
				itemDefNodes = (NodeList)xpath.evaluate(xpathExpression, domainDoc, XPathConstants.NODESET);
			} catch (XPathExpressionException xpe) {
				logger.error("Invalid XPath expression = " + xpathExpression);
			}
			if(itemDefNodes != null) {
				for(int i=0; i<itemDefNodes.getLength(); i++) {
					Node itemDefNode = itemDefNodes.item(i);
					Element itemDefElement = (Element)itemDefNode;
					String itemDefOID = itemDefElement.getAttribute("OID");
					// check whether we do already have this OID registered/used
					if(uniqueItemDefOIDs.contains(itemDefOID)) {
						// a duplicate ItemDef-OID - remove the duplicate node
						logger.debug("Removing duplicate template ItemDef with OID = " + itemDefOID);
						itemDefNode.getParentNode().removeChild(itemDefNode);
					} else {
						// a "new" ItemDef-OID: register it
						uniqueItemDefOIDs.add(itemDefOID);
					}
				}
			}
			// add def:StandardOID to ItemGroupDef
			xpathExpression = "//ItemGroupDef";
			NodeList itemGroupDefNodes = null;
			try {
				itemGroupDefNodes = (NodeList)xpath.evaluate(xpathExpression, domainDoc, XPathConstants.NODESET);
			} catch (XPathExpressionException xpe) {
				logger.error("Invalid XPath expression = " + xpathExpression);
			}
			for(int i=0; i<itemGroupDefNodes.getLength(); i++) {
				Element itemGroupDefElement = (Element)itemGroupDefNodes.item(i);
				itemGroupDefElement.setAttribute("def:StandardOID", props.getSdtmigStandardPrefix() + props.getSdtmigVersion());
			}
			// get the Name of the ItemDef, this is the variable name
			xpathExpression = "//ItemDef";
			itemDefNodes = null;
			try {
				itemDefNodes = (NodeList)xpath.evaluate(xpathExpression, domainDoc, XPathConstants.NODESET);
			} catch (XPathExpressionException xpe) {
				logger.error("Invalid XPath expression = " + xpathExpression);
			}
			// we will remove/replace CodeListRef for the variables that have information in the USDM
			// 2026-10-14: we also need to remove duplicate ItemDefs such as for STUDYID, VISITNUM, ...
			for(int i=0; i<itemDefNodes.getLength(); i++) {
				Element itemDefElement = (Element)itemDefNodes.item(i);
				String itemDefName = itemDefElement.getAttribute("Name");
				// do we have information for this variable from the USDM?
				if(distinctVariablesForValueList.contains(itemDefName)) {
					logger.info("Replacing CodeListRef by ValueListRef");
					NodeList codeListRefElements = itemDefElement.getElementsByTagName("CodeListRef");
					// remove these for the moment
					for(int j=0; j<codeListRefElements.getLength(); j++) {
						Element codeListRefElement = (Element)codeListRefElements.item(j);
						codeListRefElement.getParentNode().removeChild(codeListRefElement);
					}
					// add a ValueListRef element - we cannot use def:ValueListRef yet
					Element valueListRefElement = itemDefElement.getOwnerDocument().createElement("ValueListRef");
					valueListRefElement.setAttribute("ValueListOID", "VL." + itemDefName);
					itemDefElement.appendChild(valueListRefElement);
				} else if(itemDefName.endsWith("TESTCD") || itemDefName.endsWith("TEST")) {  // EXPERIMENTAL 2026-09-23
					NodeList codeListRefElements = itemDefElement.getElementsByTagName("CodeListRef");
					// remove these for the moment
					for(int j=0; j<codeListRefElements.getLength(); j++) {
						Element codeListRefElement = (Element)codeListRefElements.item(j);
						codeListRefElement.getParentNode().removeChild(codeListRefElement);
					}
					// now add the reference to the subset codelist
					Element codeListRefElement = itemDefElement.getOwnerDocument().createElement("CodeListRef");
					codeListRefElement.setAttribute("CodeListOID","CL." + itemDefName + ".SUBSET");
					itemDefElement.appendChild(codeListRefElement);
				}
			}
			// we need to make it a string again as there may have been changes
			// but we also need to remove any possible XML declaration and the ODM element
			DOMPrinter pr = new DOMPrinter(domainDoc);
			xml = pr.printDomDocumentToString();
			int odmStartIndex = xml.indexOf("<ODM>");
			if(odmStartIndex > -1) xml = xml.substring(odmStartIndex+5);
			if(xml.endsWith("</ODM>")) xml = xml.substring(0,xml.length()-6);
			
			// go to the CodeListRef element, we make a list of them so that we can retrieve the corresponding def (CodeList)
			// from the CDISC-Library
			NodeList codeListRefs = null;
			xpathExpression = "//ItemDef/CodeListRef";
			try {
				codeListRefs = (NodeList)xpath.evaluate(xpathExpression, domainDoc, XPathConstants.NODESET);
			} catch (XPathExpressionException xpe) {
				logger.error("Invalid XPath expression = " + xpathExpression);
			}
			if(codeListRefs != null) {
				for(int i=0; i<codeListRefs.getLength(); i++) {
					Element codeListRefElement = (Element)codeListRefs.item(i);
					String codeListOID = codeListRefElement.getAttribute("CodeListOID");
					logger.info("Found template CodeListOID = " + codeListOID);
					if(templateCodeListOIDs.contains(codeListOID) == false) templateCodeListOIDs.add(codeListOID);
				}
			}
			// System.out.println("rawDefineXML = " + rawDefineXMLForTesting);
			
		} catch (TransformerConfigurationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    	
    	return xml;
    } 
    
    // Private methods
    private Document xmlStringToDocument(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(new InputSource(new StringReader(xml)));
    }
    
    // ONLY FOR TESTING

	public static void main(String[] args) {
		Domain2DefineXMLCDISCLibrary d2d = new Domain2DefineXMLCDISCLibrary();
		d2d.domainToDefineXML("VS");
	}

	public void setSdtmDomainDefClassMap(HashMap<String, String> sdtmDomainDefClassMap) {
		this.sdtmDomainDefClassMap = sdtmDomainDefClassMap;
	}

	public ArrayList<String> getTemplateCodeListOIDs() {
		return templateCodeListOIDs;
	}

	public void setDistinctVariablesForValueList(ArrayList<String> distinctVariablesForValueList) {
		this.distinctVariablesForValueList = distinctVariablesForValueList;
	}

}
