USDM2DefineXML is a POC (proof-of-concept) software to generate a define.xml including "ValueLists" and even "subset CodeLists", starting from a USDM file with (references to) CDISC "Biomedical Concepts" and "SDTM Dataset Specializations".
To work with the software, you will need to have your own CDISC Library API key, and copy it into the "properties.dat" file.
As soon as the CDISC "CRF Specializations" become available through the CDISC Library API, we also want to try to automatically generate the mapping scripts to generate SDTM datasets, and embed them in the define.xml itself (under MethodDef).
The source code is still very raw and not very nice, but that's typical for a POC.
