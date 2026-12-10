package com.xml4pharma.usdmdefinexml.define;

import java.util.ArrayList;

/** Simple class representing a custom/subset CodeList for --TESTCD and --TEST variables.
 * It contains EnumeratedItem elements with CodedValue and NCI code */

public class TestCDTestCodeList {
	
	private ArrayList<EnumeratedItem> enumeratedItems;
	
	/** Constructor */
	public TestCDTestCodeList() {
		enumeratedItems = new ArrayList<EnumeratedItem>();
	}
	
	public void addEnumeratedItemWithNCICode(String enumeratedItemCodedValue, String enumeratedItemNCICode) {
		// First check whether the value is already present
		for(EnumeratedItem en : enumeratedItems) {
			if(en.getEnumeratedItemCodedValue().equals(enumeratedItemCodedValue)) return; // do NOT add - it is already present
		}
		// generate a new one, and add it
		EnumeratedItem item = new EnumeratedItem(enumeratedItemCodedValue, enumeratedItemNCICode);
		enumeratedItems.add(item);
	}
	
	public String toXML() {
		// TODO: is it also possible to retrieve the decoded value? We can then use CodeListItem instead of EnumeratedItem
		String xml = "";
		for(EnumeratedItem enumeratedItem : enumeratedItems) {
			xml += "\n<EnumeratedItem CodedValue=\"" + enumeratedItem.getEnumeratedItemCodedValue() + "\">" + "\n";
			if(enumeratedItem.getEnumeratedItemNCICode() != null) {
					xml += "<Alias Context=\"nci:ExtCodeID\" Name=\"" + enumeratedItem.getEnumeratedItemNCICode() + "\" />" + "\n";
			}
			xml += "</EnumeratedItem>";
		}
		return xml;
	}

	/** Inner class to keep the   */
	public class EnumeratedItem {
        private String enumeratedItemCodedValue;
        private String enumeratedItemNCICode;

        public EnumeratedItem(String enumeratedItemCodedValue, String enumeratedItemNCICode) {
            this.enumeratedItemCodedValue = enumeratedItemCodedValue;
            this.enumeratedItemNCICode = enumeratedItemNCICode;
        }

        public String getEnumeratedItemCodedValue() {
            return enumeratedItemCodedValue;
        }

        public String getEnumeratedItemNCICode() {
            return enumeratedItemNCICode;
        }
    }

	public ArrayList<EnumeratedItem> getEnumeratedItems() {
		return enumeratedItems;
	}
}
