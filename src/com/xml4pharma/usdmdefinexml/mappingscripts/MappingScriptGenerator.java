package com.xml4pharma.usdmdefinexml.mappingscripts;

import java.io.StringReader;
import java.util.HashMap;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.apache.log4j.Logger;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

import com.xml4pharma.usdmdefinexml.utils.DOMPrinter;
import com.xml4pharma.usdmdefinexml.utils.Properties;


/** A class for adding Mapping script refereces to a snippet of ItemGroupDef + ItemDef as XML text */
public class MappingScriptGenerator {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	private Properties props;
	
	private String mappingScriptXML;
	private HashMap<String, Mapping> variableMappingMap;  // will be passed so that it can be updated
	private String sdtmDomain;
	
	
	//String rootElementOpen = "<ODM xmlns=\"http://www.cdisc.org/ns/odm/v1.3\">";
	String rootElementOpen = "<ODM>";  // we first try without namespace
	String rootElementClose = "</ODM>";
	
	private XPath xpath;
	private String xpathExpression;
	
	
	/** Constructor */
	public MappingScriptGenerator(String mappingScriptXML) {
		this.mappingScriptXML = mappingScriptXML;
		props = Properties.getInstance();
	}
	
	/** Returns the updated XML */
	public String getUpdatedTemplateDomainXML() {
		// TODO: First we make it a DOM document
		mappingScriptXML = rootElementOpen + mappingScriptXML + rootElementClose;
		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();  
        DocumentBuilder builder;  
        Document xmlDoc = null;
        try {  
            builder = factory.newDocumentBuilder();  
            xmlDoc = builder.parse( new InputSource( new StringReader( mappingScriptXML )) ); 
        } catch (Exception e) {  
            e.printStackTrace();  
        } 
        if(xmlDoc == null) return mappingScriptXML;  // something went wrong
        xpath = XPathFactory.newInstance().newXPath();
        // we need the domain for SDTM "DOMAIN" script
        xpathExpression = "//ItemGroupDef[1]/@Domain";  // there should only be 1 ItemGroupDef
        try {
        	sdtmDomain = (String)xpath.evaluate(xpathExpression, xmlDoc, XPathConstants.STRING);
        } catch (XPathExpressionException xpe) {
        	logger.error("Invalid XPath expression = " + xpathExpression);
        }
        // get the ItemRefs
        xpathExpression = "//ItemRef";  // NO NAMESPACE!
        NodeList nl = null;
        try {
        	nl = (NodeList)xpath.evaluate(xpathExpression, xmlDoc, XPathConstants.NODESET);
        } catch (XPathExpressionException xpe) {
        	logger.error("Invalid XPath expression = " + xpathExpression);
        }
		if(nl == null) return mappingScriptXML;
		for(int i=0; i<nl.getLength(); i++) {
			Element itemRefElement = (Element)nl.item(i);
			String itemOID = itemRefElement.getAttribute("ItemOID");
			String methodOID = "MT." + itemOID;
			
			// check whether there already is such a method and has a mapping script
			Mapping mapping = variableMappingMap.get(methodOID);
			logger.debug("initial mapping = " + mapping);
			if(mapping == null) {  // no such mapping yet, create one. TODO: variable-specific
				logger.debug("Generating new mapping for ItemOID = " + itemOID);
				Mapping newMapping = generateMapping(itemOID);
				logger.debug("newMapping = " + newMapping);
				if(newMapping != null) logger.debug("newMapping script = " + newMapping.getMappingScript());
				if(newMapping != null) {
					variableMappingMap.put(methodOID, newMapping);
					itemRefElement.setAttribute("MethodOID",methodOID);
				} else {
					logger.debug("No Mapping possible yet for ItemOID = " + itemOID);
				}
			} else {  // existing mapping
				itemRefElement.setAttribute("MethodOID",methodOID);
			}
			
		}
		DOMPrinter pr = new DOMPrinter(xmlDoc);
		mappingScriptXML = pr.printDomDocumentToString();
		// remove <ODM> and </ODM> - it may be that there is an <?xml declartion before
		int odmIndex = mappingScriptXML.indexOf(rootElementOpen);
		mappingScriptXML = mappingScriptXML.substring(odmIndex + rootElementOpen.length());
		mappingScriptXML = mappingScriptXML.replace(rootElementClose, "");
		//
		return mappingScriptXML;
	}

	/** Generate an appropriate mapping */
	private Mapping generateMapping(String itemOID) {
		logger.debug("Starting generating new mapping for itemOID = " + itemOID);
		if(itemOID.equals(props.getItemOIDPrefix() + "STUDYID")) {
			logger.debug("Mapping case STUDYID");
			String mappingScript = "$STUDYID = '" + props.getStudyId() + "';";
			Mapping m = new Mapping("MT." + itemOID, "Sponsor defined Study-ID", mappingScript);
			return m;
		} else if(itemOID.equals(props.getItemOIDPrefix() + "DOMAIN")) {
			logger.debug("Mapping case DOMAIN");
			String mappingScript = "$DOMAIN = '" + sdtmDomain + "';";
			Mapping m = new Mapping("MT." + itemOID, "Sponsor assigned SDTM domain", mappingScript);
			return m;
		} else if(itemOID.equals(props.getItemOIDPrefix() + "USUBJID")) {
			logger.debug("Mapping case USUBJID");
			String mappingScript = "$USUBJID = usubjid();";
			Mapping m = new Mapping("MT." + itemOID,"Subject Identifier from source data", mappingScript);
			return m;
		} else if(itemOID.endsWith("SEQ")) {  // TODO? Refine to "yy.xxSEQ"
			logger.debug("Mapping case --SEQ");
			String mappingScript = "$" + itemOID + " = $SEQUENCE;";
			Mapping m = new Mapping("MT." + itemOID,"Assigned Sequence Number", mappingScript);
			return m;
		} else {
			// TODO: extend this
			logger.debug("Returnung null mapping");
			return null;
		}
	}
	
	// Setters
	public void setVariableMappingMap(HashMap<String, Mapping> variableMappingMap) {
		this.variableMappingMap = variableMappingMap;
	}

}
