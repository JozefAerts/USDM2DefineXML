package com.xml4pharma.usdmdefinexml.utils;

import java.io.*;
import org.w3c.dom.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.*;


import java.io.File;
import java.io.StringWriter;

import org.w3c.dom.*;

import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.*;

import org.apache.log4j.*;

 
/**
 * @author Jozef Aerts
 * A class to print a DOM document to either file or standard output or to String
 */
public class DOMPrinter {
	
	static Logger logger = Logger.getLogger("MYLOGGER");
	
	private Document doc;
	private File file;
	
	public DOMPrinter(Document doc, File file) {
		this.doc = doc;
		this.file = file;
	}
	
	public DOMPrinter(Document doc) {
		this.doc = doc;
		this.file = null;
	}
	
	public DOMPrinter() {
	}
	
	//	prints a DOM document to file or to System.out
	public void printDomDocument() {
		if(doc == null) return;  // nothing to print
	   //if(file != null) System.out.println("Now trying to print result document to file :" + file.toString());
	   TransformerFactory tFactory =  TransformerFactory.newInstance();
		// 2017-05-21: force Saxon to be used (avoids deployment problems)
		// TransformerFactory tFactory = TransformerFactory.newInstance("net.sf.saxon.TransformerFactoryImpl",null);
	   logger.debug("tFactory = " + tFactory);
	   // suppresses warnings "Running an XSLT 1.0 stylesheet with an XSLT 2.0 processor"
	   // ONLY seems to work with Java 1.7, throws a Saxon error with Java 1.8
	   //tFactory.setAttribute("http://saxon.sf.net/feature/version-warning", Boolean.FALSE);  
	   try {
		   Transformer transformer = tFactory.newTransformer();
		   transformer.setOutputProperty(OutputKeys.INDENT, "yes");
		   transformer.setOutputProperty(OutputKeys.METHOD, "xml");
		   transformer.setOutputProperty(OutputKeys.MEDIA_TYPE, "text/xml");
		   //transformer.setOutputProperty(OutputKeys.ENCODING, "ISO-8859-1");
		   transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
		   DOMSource source = new DOMSource(doc); 
		   StreamResult result;
		   if(file != null) {
			  result = new StreamResult(file);
		   } else {
			  result = new StreamResult(System.out);
		   }
		   transformer.transform(source, result);
		   System.out.println("\n");
	   } catch (Exception e) {
		   if(file != null) {
			  logger.error("ERROR in ODMDesigner.dom.DOMPrinter: Could not write to output file " + file.getAbsolutePath());
			  e.printStackTrace();
		   } else {
			   logger.error("ERROR in ODMDesigner.dom.DOMPrinter: Could not write to console");
			   e.printStackTrace();
		   }
		   // e.printStackTrace();
		   // try at least to write to string
		   printDomDocumentToString();
	   }
	}
	
	/**	Prints the DOM document to a String */
	public String printDomDocumentToString() {
		//String htmlString = null;
		StringWriter output = new StringWriter();
		TransformerFactory tFactory =  TransformerFactory.newInstance();
		// suppresses warnings "Running an XSLT 1.0 stylesheet with an XSLT 2.0 processor"
		tFactory.setAttribute("http://saxon.sf.net/feature/version-warning", Boolean.FALSE);
		try {
			Transformer transformer = tFactory.newTransformer();
			DOMSource source = new DOMSource(doc); 
			transformer.transform(source, new StreamResult(output));
			//System.out.println("\n");
		} catch (Exception e) {
			logger.error("ODMDesigner.dom.DOMPrinter: Could not write DOM to String");
		}
		return output.toString();
	}
	
	/** Prints a single node to a String */
	public String printNode(Node node) {
		try {
	      // Set up the output transformer
	      TransformerFactory transfac = TransformerFactory.newInstance();
	      // suppresses warnings "Running an XSLT 1.0 stylesheet with an XSLT 2.0 processor"
	      transfac.setAttribute("http://saxon.sf.net/feature/version-warning", Boolean.FALSE);
	      Transformer trans = transfac.newTransformer();
	      trans.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
	      trans.setOutputProperty(OutputKeys.INDENT, "yes");
	      // Print the DOM node
	      StringWriter sw = new StringWriter();
	      StreamResult result = new StreamResult(sw);
	      DOMSource source = new DOMSource(node);
	      trans.transform(source, result);
	      String xmlString = sw.toString();
	      //System.out.println(xmlString);
	      return xmlString;
	    } catch (TransformerException e) {
	      e.printStackTrace();
	    }
	    return null;
	}

}
