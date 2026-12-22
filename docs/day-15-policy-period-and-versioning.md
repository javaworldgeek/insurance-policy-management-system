# **Day 15 – Policy Period and Versioning**

## **1. Overview**

Day 15 introduces a policy-period and versioning model to support policy transactions throughout the policy lifecycle.

Previously, the policy record contained most of the policy information, including coverage dates, premium, coverage amount and status.

However, a policy can undergo multiple transactions during its lifetime:

- Mid-Term Adjustment (MTA)
- Renewal
- Cancellation
- Reinstatement
- Out of Sequence (OOS)

Updating the same policy record without preserving historical states makes it difficult to understand how the policy changed over time.

To address this, Day 15 introduces three supporting concepts:

1. **Policy Period** – represents an individual policy term.
2. **Policy Transaction** – represents a business operation performed on a policy.
3. **Policy Version** – represents a snapshot of the policy-period state at a particular point in its transaction history.

The design separates policy identity from policy-term information and transaction history.

## **2. Domain Model**

The Day 15 domain model consists of four primary entities.

\#chatgpt-mermaid-\_r_30a\_{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;fill:rgb(13, 13, 13);}@keyframes edge-animation-frame{from{stroke-dashoffset:0;}}@keyframes dash{to{stroke-dashoffset:0;}}#chatgpt-mermaid-\_r_30a\_ .edge-animation-slow{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 50s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30a\_ .edge-animation-fast{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 20s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30a\_ .error-icon{fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30a\_ .error-text{fill:rgb(13, 13, 13);stroke:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30a\_ .edge-thickness-normal{stroke-width:1px;}#chatgpt-mermaid-\_r_30a\_ .edge-thickness-thick{stroke-width:3.5px;}#chatgpt-mermaid-\_r_30a\_ .edge-pattern-solid{stroke-dasharray:0;}#chatgpt-mermaid-\_r_30a\_ .edge-thickness-invisible{stroke-width:0;fill:none;}#chatgpt-mermaid-\_r_30a\_ .edge-pattern-dashed{stroke-dasharray:3;}#chatgpt-mermaid-\_r_30a\_ .edge-pattern-dotted{stroke-dasharray:2;}#chatgpt-mermaid-\_r_30a\_ .marker{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30a\_ .marker.cross{stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30a\_ svg{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;}#chatgpt-mermaid-\_r_30a\_ p{margin:0;}#chatgpt-mermaid-\_r_30a\_ .entityBox{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30a\_ .relationshipLabelBox{fill:rgb(243, 243, 243);opacity:0.7;background-color:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30a\_ .relationshipLabelBox rect{opacity:0.5;}#chatgpt-mermaid-\_r_30a\_ .labelBkg{background-color:rgba(243, 243, 243, 0.5);}#chatgpt-mermaid-\_r_30a\_ .edgeLabel{background-color:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30a\_ .edgeLabel .label rect{fill:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30a\_ .edgeLabel .label text{fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30a\_ .edgeLabel .label{fill:rgb(83, 154, 248);font-size:14px;}#chatgpt-mermaid-\_r_30a\_ .label{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30a\_ .edge-pattern-dashed{stroke-dasharray:8,8;}#chatgpt-mermaid-\_r_30a\_ .node rect,#chatgpt-mermaid-\_r_30a\_ .node circle,#chatgpt-mermaid-\_r_30a\_ .node ellipse,#chatgpt-mermaid-\_r_30a\_ .node polygon{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);stroke-width:1px;}#chatgpt-mermaid-\_r_30a\_ .relationshipLine{stroke:rgb(143, 143, 143);stroke-width:1px;fill:none;}#chatgpt-mermaid-\_r_30a\_ .marker{fill:none!important;stroke:rgb(143, 143, 143)!important;stroke-width:1;}#chatgpt-mermaid-\_r_30a\_ [data-look=neo].labelBkg{background-color:rgba(243, 243, 243, 0.5);}#chatgpt-mermaid-\_r_30a\_ .node .neo-node{stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node rect,#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].cluster rect,#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node polygon{stroke:url(#chatgpt-mermaid-\_r_30a\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].swimlane.cluster rect{filter:none;}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node path{stroke:url(#chatgpt-mermaid-\_r_30a\_-gradient);stroke-width:1px;}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node .outer-path{filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node .neo-line path{stroke:rgb(83, 154, 248);filter:none;}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node circle{stroke:url(#chatgpt-mermaid-\_r_30a\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].node circle .state-start{fill:#000000;}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].icon-shape .icon{fill:url(#chatgpt-mermaid-\_r_30a\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30a\_ [data-look="neo"].icon-shape .icon-neo path{stroke:url(#chatgpt-mermaid-\_r_30a\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30a\_ :root{--mermaid-font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";}POLICYUUIDidPKstringpolicy_numberUUIDcustomer_idUUIDproduct_idPOLICY_PERIODUUIDidPKUUIDpolicy_idFKintterm_numberdatestart_datedateend_datedecimalpremiumdecimalcoverage_amountstringstatustimestampissued_atPOLICY_TRANSACTIONUUIDidPKstringtransaction_numberUUIDpolicy_idFKUUIDsource_period_idFKUUIDresulting_period_idFKstringtransaction_typestringstatusdateeffective_datedatetransaction_datestringreasonPOLICY_VERSIONUUIDidPKUUIDpolicy_period_idFKUUIDtransaction_idFKintversion_numberstringsnapshot_typejsonbpolicy_snapshottimestampcreated_athasrecordssourceresultingmaintainscreates

### **2.1 Policy**

The `Policy` entity represents the permanent identity of an insurance policy.

It retains information such as:

- Policy ID
- Policy number
- Customer reference
- Product reference
- Application reference
- Creation and update timestamps

A policy can have multiple policy periods over its lifetime.

**Important design decision:** A renewal does not create a completely new policy identity. It creates a new policy period under the existing policy.

### **2.2 PolicyPeriod**

The `PolicyPeriod` entity represents an individual insurance term.

For example:

| Attribute     | Term 1          | Term 2          |
| ------------- | --------------- | --------------- |
| Policy Number | POL-2026-000001 | POL-2026-000001 |
| Term Number   | 1               | 2               |
| Start Date    | 01-Jan-2027     | 01-Jan-2028     |
| End Date      | 31-Dec-2027     | 31-Dec-2028     |
| Premium       | ₹12,500         | ₹15,000         |
| Coverage      | ₹10,00,000      | ₹15,00,000      |
| Status        | EXPIRED         | ACTIVE          |

Each period maintains its own dates, premium, coverage amount and status.

This makes it possible to preserve historical terms while allowing a policy to continue through renewals.

### **2.3 PolicyTransaction**

The `PolicyTransaction` entity records each business operation performed against a policy.

Supported transaction types:

| Transaction Type | Description                             |
| ---------------- | --------------------------------------- |
| MTA              | Mid-term policy adjustment              |
| RENEWAL          | Creates the next policy period          |
| CANCELLATION     | Cancels an active policy period         |
| REINSTATEMENT    | Reinstates a cancelled period           |
| OOS              | Processes an out-of-sequence adjustment |

Important transaction attributes:

- Transaction number
- Policy ID
- Source period ID
- Resulting period ID
- Transaction type
- Transaction status
- Effective date
- Transaction date
- Reason
- Created by
- Creation timestamp

The source and resulting period references provide traceability between a transaction and the policy period it affects.

For MTA, cancellation, reinstatement and OOS, the source and resulting period are the same.

For renewal, the source period is the existing term and the resulting period is the newly created term.

### **2.4 PolicyVersion**

The `PolicyVersion` entity stores historical snapshots of policy-period information.

Each snapshot captures the state of a policy period at a particular point in transaction processing.

The snapshot is stored as PostgreSQL `JSONB`.

Important attributes:

| Field            | Description                                     |
| ---------------- | ----------------------------------------------- |
| id               | Unique version identifier                       |
| policy_period_id | Associated policy period                        |
| transaction_id   | Associated transaction, when applicable         |
| version_number   | Sequential version number within the period     |
| snapshot_type    | INITIAL, BEFORE or AFTER                        |
| policy_snapshot  | JSONB representation of the policy-period state |
| created_at       | Snapshot creation timestamp                     |

## **3. Policy Identity vs Policy Period**

One of the most important architectural decisions in Day 15 is separating policy identity from policy-term information.

Consider a policy issued for one year and subsequently renewed.

Without a separate policy-period entity, renewal could overwrite the original policy dates, premium and coverage information.

This would make it difficult to answer questions such as:

- What was the original policy premium?
- What coverage was applicable during the first term?
- When did the second term begin?
- Which transactions modified the first term?
- What was the policy state before cancellation?

With the new design, the policy identity remains stable while each term is represented independently.

\#chatgpt-mermaid-\_r_30h\_{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;fill:rgb(13, 13, 13);}@keyframes edge-animation-frame{from{stroke-dashoffset:0;}}@keyframes dash{to{stroke-dashoffset:0;}}#chatgpt-mermaid-\_r_30h\_ .edge-animation-slow{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 50s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30h\_ .edge-animation-fast{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 20s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30h\_ .error-icon{fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30h\_ .error-text{fill:rgb(13, 13, 13);stroke:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .edge-thickness-normal{stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .edge-thickness-thick{stroke-width:3.5px;}#chatgpt-mermaid-\_r_30h\_ .edge-pattern-solid{stroke-dasharray:0;}#chatgpt-mermaid-\_r_30h\_ .edge-thickness-invisible{stroke-width:0;fill:none;}#chatgpt-mermaid-\_r_30h\_ .edge-pattern-dashed{stroke-dasharray:3;}#chatgpt-mermaid-\_r_30h\_ .edge-pattern-dotted{stroke-dasharray:2;}#chatgpt-mermaid-\_r_30h\_ .marker{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30h\_ .marker.cross{stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30h\_ svg{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;}#chatgpt-mermaid-\_r_30h\_ p{margin:0;}#chatgpt-mermaid-\_r_30h\_ .label{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .cluster-label text{fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .cluster-label span{color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .cluster-label span p{background-color:transparent;}#chatgpt-mermaid-\_r_30h\_ .label text,#chatgpt-mermaid-\_r_30h\_ span{fill:rgb(13, 13, 13);color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .node rect,#chatgpt-mermaid-\_r_30h\_ .node circle,#chatgpt-mermaid-\_r_30h\_ .node ellipse,#chatgpt-mermaid-\_r_30h\_ .node polygon,#chatgpt-mermaid-\_r_30h\_ .node path{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .rough-node .label text,#chatgpt-mermaid-\_r_30h\_ .node .label text,#chatgpt-mermaid-\_r_30h\_ .image-shape .label,#chatgpt-mermaid-\_r_30h\_ .icon-shape .label{text-anchor:middle;}#chatgpt-mermaid-\_r_30h\_ .node .katex path{fill:#000;stroke:#000;stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .rough-node .label,#chatgpt-mermaid-\_r_30h\_ .node .label,#chatgpt-mermaid-\_r_30h\_ .image-shape .label,#chatgpt-mermaid-\_r_30h\_ .icon-shape .label{text-align:center;}#chatgpt-mermaid-\_r_30h\_ .node.clickable{cursor:pointer;}#chatgpt-mermaid-\_r_30h\_ .root .anchor path{fill:rgb(143, 143, 143)!important;stroke-width:0;stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30h\_ .arrowheadPath{fill:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30h\_ .edgePath .path{stroke:rgb(143, 143, 143);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .flowchart-link{stroke:rgb(143, 143, 143);fill:none;}#chatgpt-mermaid-\_r_30h\_ .edgeLabel{background-color:rgb(252, 252, 252);text-align:center;}#chatgpt-mermaid-\_r_30h\_ .edgeLabel p{background-color:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30h\_ .edgeLabel rect{opacity:0.5;background-color:rgb(252, 252, 252);fill:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30h\_ .labelBkg{background-color:rgba(252, 252, 252, 0.5);}#chatgpt-mermaid-\_r_30h\_ .cluster rect{fill:rgb(243, 243, 243);stroke:rgba(0, 0, 0, 0.1);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .cluster text{fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ .cluster span{color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ div.mermaidTooltip{position:absolute;text-align:center;max-width:200px;padding:2px;font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:12px;background:rgb(243, 243, 243);border:1px solid rgba(0, 0, 0, 0.1);border-radius:2px;pointer-events:none;z-index:100;}#chatgpt-mermaid-\_r_30h\_ .flowchartTitleText{text-anchor:middle;font-size:18px;fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30h\_ rect.text{fill:none;stroke-width:0;}#chatgpt-mermaid-\_r_30h\_ .icon-shape,#chatgpt-mermaid-\_r_30h\_ .image-shape{background-color:rgb(252, 252, 252);text-align:center;}#chatgpt-mermaid-\_r_30h\_ .icon-shape p,#chatgpt-mermaid-\_r_30h\_ .image-shape p{background-color:rgb(252, 252, 252);padding:2px;}#chatgpt-mermaid-\_r_30h\_ .icon-shape .label rect,#chatgpt-mermaid-\_r_30h\_ .image-shape .label rect{opacity:0.5;background-color:rgb(252, 252, 252);fill:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30h\_ .label-icon{display:inline-block;height:1em;overflow:visible;vertical-align:-0.125em;}#chatgpt-mermaid-\_r_30h\_ .node .label-icon path{fill:currentColor;stroke:revert;stroke-width:revert;}#chatgpt-mermaid-\_r_30h\_ .node .neo-node{stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node rect,#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].cluster rect,#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node polygon{stroke:url(#chatgpt-mermaid-\_r_30h\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].swimlane.cluster rect{filter:none;}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node path{stroke:url(#chatgpt-mermaid-\_r_30h\_-gradient);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node .outer-path{filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node .neo-line path{stroke:rgb(83, 154, 248);filter:none;}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node circle{stroke:url(#chatgpt-mermaid-\_r_30h\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].node circle .state-start{fill:#000000;}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].icon-shape .icon{fill:url(#chatgpt-mermaid-\_r_30h\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30h\_ [data-look="neo"].icon-shape .icon-neo path{stroke:url(#chatgpt-mermaid-\_r_30h\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30h\_ .node text{font-size:14px;font-weight:600;letter-spacing:normal;fill:rgb(0, 79, 153);}#chatgpt-mermaid-\_r_30h\_ .edgeLabels text{font-size:13px;font-weight:600;letter-spacing:-0.08px;fill:rgb(0, 79, 153);}#chatgpt-mermaid-\_r_30h\_ .node tspan[font-weight="normal"],#chatgpt-mermaid-\_r_30h\_ .edgeLabels tspan[font-weight="normal"]{font-weight:600;}#chatgpt-mermaid-\_r_30h\_ .edgeLabel .label rect{opacity:1;rx:13px;ry:13px;fill:rgb(245, 250, 255);stroke:rgb(206, 219, 229);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .node rect,#chatgpt-mermaid-\_r_30h\_ .node circle,#chatgpt-mermaid-\_r_30h\_ .node ellipse,#chatgpt-mermaid-\_r_30h\_ .node polygon,#chatgpt-mermaid-\_r_30h\_ .node path{fill:rgb(229, 243, 255);stroke:rgba(0, 0, 0, 0.1);stroke-width:1px;}#chatgpt-mermaid-\_r_30h\_ .node rect{rx:16px;ry:16px;}#chatgpt-mermaid-\_r_30h\_ .mermaid-decision .label-container{fill:rgb(245, 250, 255);stroke:rgb(206, 219, 229);stroke-dasharray:2,2;}#chatgpt-mermaid-\_r_30h\_ .edgePaths .flowchart-link{stroke:rgb(143, 143, 143);stroke-width:1px;stroke-linecap:round;stroke-linejoin:round;}#chatgpt-mermaid-\_r_30h\_ .marker{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30h\_ :root{--mermaid-font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";}Policy: POL-2026-000001Policy Period - Term 1Policy Period - Term 2Version History - Term 1Version History - Term 2Transactions on Term 1Transactions on Term 2

This model also allows transaction history and version history to be maintained independently for each policy period.

## **4. Policy Period Status Management**

The implementation supports the following policy-period statuses:

| Status    | Meaning                                                                          |
| --------- | -------------------------------------------------------------------------------- |
| ACTIVE    | Policy period is active                                                          |
| EXPIRED   | Policy period has reached the end of its term or has been expired during renewal |
| CANCELLED | Policy period has been cancelled                                                 |
| LAPSED    | Status reserved for lapse-related lifecycle handling                             |

### **4.1 Status transitions implemented in Day 15**

\#chatgpt-mermaid-\_r_30o\_{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;fill:rgb(13, 13, 13);}@keyframes edge-animation-frame{from{stroke-dashoffset:0;}}@keyframes dash{to{stroke-dashoffset:0;}}#chatgpt-mermaid-\_r_30o\_ .edge-animation-slow{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 50s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30o\_ .edge-animation-fast{stroke-dasharray:9,5!important;stroke-dashoffset:900;animation:dash 20s linear infinite;stroke-linecap:round;}#chatgpt-mermaid-\_r_30o\_ .error-icon{fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30o\_ .error-text{fill:rgb(13, 13, 13);stroke:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .edge-thickness-normal{stroke-width:1px;}#chatgpt-mermaid-\_r_30o\_ .edge-thickness-thick{stroke-width:3.5px;}#chatgpt-mermaid-\_r_30o\_ .edge-pattern-solid{stroke-dasharray:0;}#chatgpt-mermaid-\_r_30o\_ .edge-thickness-invisible{stroke-width:0;fill:none;}#chatgpt-mermaid-\_r_30o\_ .edge-pattern-dashed{stroke-dasharray:3;}#chatgpt-mermaid-\_r_30o\_ .edge-pattern-dotted{stroke-dasharray:2;}#chatgpt-mermaid-\_r_30o\_ .marker{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ .marker.cross{stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ svg{font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";font-size:16px;}#chatgpt-mermaid-\_r_30o\_ p{margin:0;}#chatgpt-mermaid-\_r_30o\_ defs [id$="-barbEnd"]{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ g.stateGroup text{fill:rgb(83, 154, 248);stroke:none;font-size:10px;}#chatgpt-mermaid-\_r_30o\_ g.stateGroup text{fill:rgb(13, 13, 13);stroke:none;font-size:10px;}#chatgpt-mermaid-\_r_30o\_ g.stateGroup .state-title{font-weight:bolder;fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ g.stateGroup rect{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30o\_ g.stateGroup line{stroke:rgb(143, 143, 143);stroke-width:1;}#chatgpt-mermaid-\_r_30o\_ .transition{stroke:rgb(143, 143, 143);stroke-width:1;fill:none;}#chatgpt-mermaid-\_r_30o\_ .stateGroup .composit{fill:transparent;border-bottom:1px;}#chatgpt-mermaid-\_r_30o\_ .stateGroup .alt-composit{fill:#e0e0e0;border-bottom:1px;}#chatgpt-mermaid-\_r_30o\_ .state-note{stroke:rgb(107, 198, 127);fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30o\_ .state-note text{fill:rgb(13, 13, 13);stroke:none;font-size:10px;}#chatgpt-mermaid-\_r_30o\_ .stateLabel .box{stroke:none;stroke-width:0;fill:rgb(222, 234, 251);opacity:0.5;}#chatgpt-mermaid-\_r_30o\_ .edgeLabel .label rect{fill:rgb(222, 234, 251);opacity:0.5;}#chatgpt-mermaid-\_r_30o\_ .edgeLabel{background-color:rgb(252, 252, 252);text-align:center;}#chatgpt-mermaid-\_r_30o\_ .edgeLabel p{background-color:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30o\_ .edgeLabel rect{opacity:0.5;background-color:rgb(252, 252, 252);fill:rgb(252, 252, 252);}#chatgpt-mermaid-\_r_30o\_ .edgeLabel .label text{fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .label div .edgeLabel{color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .stateLabel text{fill:rgb(13, 13, 13);font-size:10px;font-weight:bold;}#chatgpt-mermaid-\_r_30o\_ .node circle.state-start{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ .node .fork-join{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ .node circle.state-end{fill:rgb(83, 154, 248);stroke:transparent;stroke-width:1.5;}#chatgpt-mermaid-\_r_30o\_ .end-state-inner{fill:transparent;stroke-width:1.5;}#chatgpt-mermaid-\_r_30o\_ .node rect{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);stroke-width:1px;}#chatgpt-mermaid-\_r_30o\_ .node polygon{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);stroke-width:1px;}#chatgpt-mermaid-\_r_30o\_ [id$="-barbEnd"]{fill:rgb(143, 143, 143);}#chatgpt-mermaid-\_r_30o\_ .statediagram-cluster rect{fill:rgb(222, 234, 251);stroke:rgb(83, 154, 248);stroke-width:1px;}#chatgpt-mermaid-\_r_30o\_ .cluster-label,#chatgpt-mermaid-\_r_30o\_ .nodeLabel{color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .statediagram-cluster rect.outer{rx:5px;ry:5px;}#chatgpt-mermaid-\_r_30o\_ .statediagram-state .divider{stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30o\_ .statediagram-state .title-state{rx:5px;ry:5px;}#chatgpt-mermaid-\_r_30o\_ .statediagram-cluster.statediagram-cluster .inner{fill:transparent;}#chatgpt-mermaid-\_r_30o\_ .statediagram-cluster.statediagram-cluster-alt .inner{fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30o\_ .statediagram-cluster .inner{rx:0;ry:0;}#chatgpt-mermaid-\_r_30o\_ .statediagram-state rect.basic{rx:5px;ry:5px;}#chatgpt-mermaid-\_r_30o\_ .statediagram-state rect.divider{stroke-dasharray:10,10;fill:rgb(243, 243, 243);}#chatgpt-mermaid-\_r_30o\_ .note-edge{stroke-dasharray:5;}#chatgpt-mermaid-\_r_30o\_ .statediagram-note rect{fill:rgb(243, 243, 243);stroke:rgb(107, 198, 127);stroke-width:1px;rx:0;ry:0;}#chatgpt-mermaid-\_r_30o\_ .statediagram-note rect{fill:rgb(243, 243, 243);stroke:rgb(107, 198, 127);stroke-width:1px;rx:0;ry:0;}#chatgpt-mermaid-\_r_30o\_ .statediagram-note text{fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .statediagram-note .nodeLabel{color:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ .statediagram .edgeLabel{color:red;}#chatgpt-mermaid-\_r_30o\_ [id$="-dependencyStart"],#chatgpt-mermaid-\_r_30o\_ [id$="-dependencyEnd"]{fill:rgb(143, 143, 143);stroke:rgb(143, 143, 143);stroke-width:1;}#chatgpt-mermaid-\_r_30o\_ .statediagramTitleText{text-anchor:middle;font-size:18px;fill:rgb(13, 13, 13);}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].statediagram-cluster rect{fill:rgb(222, 234, 251);stroke:url(#chatgpt-mermaid-\_r_30o\_-gradient);stroke-width:1;}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].statediagram-cluster rect.outer{rx:5px;ry:5px;filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ .node .neo-node{stroke:rgb(83, 154, 248);}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node rect,#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].cluster rect,#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node polygon{stroke:url(#chatgpt-mermaid-\_r_30o\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].swimlane.cluster rect{filter:none;}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node path{stroke:url(#chatgpt-mermaid-\_r_30o\_-gradient);stroke-width:1px;}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node .outer-path{filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node .neo-line path{stroke:rgb(83, 154, 248);filter:none;}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node circle{stroke:url(#chatgpt-mermaid-\_r_30o\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].node circle .state-start{fill:#000000;}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].icon-shape .icon{fill:url(#chatgpt-mermaid-\_r_30o\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ [data-look="neo"].icon-shape .icon-neo path{stroke:url(#chatgpt-mermaid-\_r_30o\_-gradient);filter:drop-shadow( 1px 2px 2px rgba(185,185,185,1));}#chatgpt-mermaid-\_r_30o\_ :root{--mermaid-font-family:-apple-system-body,ui-sans-serif,-apple-system,system-ui,"Segoe UI",Helvetica,"Apple Color Emoji",Arial,sans-serif,"Segoe UI Emoji","Segoe UI Symbol";}ACTIVEEXPIREDCANCELLEDRenewalCancellationReinstatement

The diagram represents the transitions implemented by the Day 15 transaction services.

`LAPSED` is available as a supported status value in the database schema, but automated lapse processing is not part of the current Day 15 implementation.

## **5. Policy Versioning Strategy**

### **5.1 Why snapshots?**

A transaction changes policy information.

To preserve the state before and after the change, Day 15 captures snapshots.

For example, suppose an MTA changes the premium from ₹12,500 to ₹14,500.

The transaction records:

**Before transaction**

```
{
  "premium": 12500.00,
  "coverageAmount": 1000000.00,
  "status": "ACTIVE"
}
```

**After transaction**

```
{
  "premium": 14500.00,
  "coverageAmount": 1000000.00,
  "status": "ACTIVE"
}
```

The two snapshots allow the application to understand the impact of the transaction without relying only on the current policy-period record.

### **5.2 Snapshot types**

The implementation supports three snapshot types.

| Snapshot Type | Purpose                                |
| ------------- | -------------------------------------- |
| INITIAL       | Initial state of a policy period       |
| BEFORE        | State immediately before a transaction |
| AFTER         | State immediately after a transaction  |

**INITIAL snapshot**

Created when a policy period is first established.

For the initial policy period, the initial snapshot is created as part of the existing-policy migration.

For a renewal, a new INITIAL snapshot is created for the newly created period.

**BEFORE snapshot**

Captures the policy-period state before a transaction changes it.

**AFTER snapshot**

Captures the resulting policy-period state after the transaction changes it.

### **5.3 Snapshot structure**

The current implementation captures the following fields in the JSONB snapshot:

| Field          | Description            |
| -------------- | ---------------------- |
| policyId       | Policy identifier      |
| policyNumber   | Policy number          |
| termNumber     | Policy term            |
| startDate      | Period start date      |
| endDate        | Period end date        |
| premium        | Policy premium         |
| coverageAmount | Coverage amount        |
| status         | Policy-period status   |
| issuedAt       | Period issue timestamp |

Example:

```
{
  "policyId": "11111111-1111-1111-1111-111111111111",
  "policyNumber": "POL-2026-000001",
  "termNumber": 1,
  "startDate": "2027-01-01",
  "endDate": "2027-12-31",
  "premium": 12500.00,
  "coverageAmount": 1000000.00,
  "status": "ACTIVE",
  "issuedAt": "2027-01-01T10:00:00"
}
```

The example is illustrative.

## **6. Version Numbering**

Version numbers are maintained independently for each policy period.

For example, a policy's first term might have:

| Version | Snapshot Type | Transaction           |
| ------- | ------------- | --------------------- |
| 1       | INITIAL       | Initial policy period |
| 2       | BEFORE        | MTA                   |
| 3       | AFTER         | MTA                   |
| 4       | BEFORE        | Cancellation          |
| 5       | AFTER         | Cancellation          |
| 6       | BEFORE        | Reinstatement         |
| 7       | AFTER         | Reinstatement         |

After renewal, the new policy period starts its own version sequence:

| Version | Snapshot Type | Transaction |
| ------- | ------------- | ----------- |
| 1       | INITIAL       | Renewal     |

This separation ensures that the version history of one term does not interfere with the version history of another.

### **6.1 Version number generation**

The transaction service retrieves the latest version number for the relevant policy period and increments it.

Conceptually:

\\[ NextVersion = LatestVersion + 1 \\]

The implementation uses the `PolicyVersionRepository` to retrieve the latest version for a period.

The service then creates and persists the next snapshot.

## **7. Renewal and Versioning**

Renewal is the transaction that demonstrates the value of separating policy periods and version histories.

Suppose a policy has completed its first term.

The renewal operation performs the following:

1. Identifies the active policy period.
2. Validates that it is the latest policy term.
3. Captures the BEFORE snapshot of the existing period.
4. Marks the existing period EXPIRED.
5. Captures the AFTER snapshot of the expired period.
6. Creates the next policy period with an incremented term number.
7. Creates an INITIAL snapshot for the new period.
8. Marks the renewal transaction COMPLETED.

The result is two separate policy periods under one policy identity.

The historical term remains available, and the new term starts with its own version history.

## **8. Database Constraints and Integrity**

The Day 15 database schema introduces constraints to protect policy-period and transaction consistency.

### **8.1 Policy period constraints**

The `policy_periods` table includes:

- Unique constraint on `(policy_id, term_number)`.
- Positive term-number validation.
- End date greater than or equal to start date.
- Non-negative premium.
- Positive coverage amount when provided.
- Valid policy-period status values.
- Partial unique index to allow only one ACTIVE period per policy.

The partial unique index provides database-level protection against multiple active policy periods for the same policy.

### **8.2 Policy transaction constraints**

The `policy_transactions` table includes:

- Unique transaction number.
- Foreign key to policy.
- Foreign key to source policy period.
- Optional foreign key to resulting policy period.
- Optional self-reference to an original transaction.
- Valid transaction type.
- Valid transaction status.

### **8.3 Policy version constraints**

The `policy_versions` table includes:

- Foreign key to policy period.
- Optional foreign key to transaction.
- Unique `(policy_period_id, version_number)`.
- Valid snapshot type.
- JSONB storage for policy snapshots.

These constraints help preserve referential integrity and prevent duplicate version numbers within the same period.

## **9. Concurrency Protection**

Policy transactions can be initiated by multiple requests.

For example, two users might attempt to process an MTA against the same active policy period at approximately the same time.

Without concurrency control, both requests could read the same state and attempt to modify it.

The current implementation uses pessimistic locking when retrieving the active policy period for transaction processing.

The repository exposes a `findByPolicyIdAndStatusForUpdate` query using:

`@Lock(LockModeType.PESSIMISTIC_WRITE)`

This requests a database write lock on the selected policy-period row.

The intent is to serialize competing transactions against the same active period while the transaction is being processed.

The database constraints provide additional protection, particularly for the one-active-period rule and unique version numbers.

## **10. Transaction Atomicity**

Each policy transaction service operation uses Spring's `@Transactional` boundary.

The following operations participate in the same database transaction:

1. Transaction record creation.
2. BEFORE snapshot creation.
3. Policy-period modification.
4. AFTER snapshot creation.
5. Transaction completion.

For renewal, the new period and its INITIAL snapshot are also part of the same transaction.

If an exception occurs during processing, the database transaction is rolled back.

The use of `saveAndFlush()` ensures pending persistence changes are flushed to the database within the transaction. It does not independently commit the transaction.

## **11. Architectural Decisions**

| Decision                         | Rationale                                      |
| -------------------------------- | ---------------------------------------------- |
| Separate Policy and PolicyPeriod | Preserve policy identity across multiple terms |
| Separate PolicyTransaction       | Maintain a record of business operations       |
| Separate PolicyVersion           | Preserve historical policy-period states       |
| JSONB snapshots                  | Store flexible policy-state representations    |
| Per-period version numbering     | Maintain independent history for each term     |
| BEFORE and AFTER snapshots       | Capture transaction impact                     |
| INITIAL snapshot                 | Establish the starting state of a period       |
| Pessimistic locking              | Protect concurrent transaction processing      |
| Database constraints             | Enforce key integrity rules                    |

## **12. Current Scope and Limitations**

The Day 15 implementation establishes the foundation for transaction history and versioning.

The following capabilities are not yet implemented:

- Full historical reconstruction of policy state at any arbitrary date.
- Automated OOS replay and reprocessing of later transactions.
- Request idempotency.
- Transaction reversal and compensating transactions.
- Detailed actor-based audit history.
- Maker-checker approval.
- Business-date calendar and holiday management.
- Automated lapse processing.
- Product and state-specific configuration versioning.

These capabilities should be introduced only in their appropriate assignments within the existing 30-day roadmap.

## **13. Summary**

Day 15 establishes a more robust policy data model by separating policy identity, policy periods, transactions and versions.

The design provides:

- Multiple policy terms under one policy identity.
- Transaction traceability.
- Historical snapshots.
- Independent version sequences for each policy period.
- Database-level integrity constraints.
- Concurrency protection through pessimistic locking.
- Atomic transaction processing.

This architecture provides the foundation for reliable policy lifecycle management and future transaction capabilities.