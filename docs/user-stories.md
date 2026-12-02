# **Day 02 – User Stories & Acceptance Criteria**

**Project:** Insurance Policy Management System\
**Module:** New Business – Policy Application\
**Document Type:** Agile Requirements

These five user stories define the initial business workflow for your Insurance Policy Management System. They can later be converted into Jira stories, REST API requirements, Java service logic, and test cases.

## **US-001: Create Policy Application**

Priority: High

**User Story**

As an insurance agent, I want to create a new policy application so that I can initiate insurance coverage for a customer.

**Acceptance Criteria**

| AC ID    | Acceptance Criteria                                                                                             |
| -------- | --------------------------------------------------------------------------------------------------------------- |
| AC-001.1 | The system shall allow an agent to enter customer details, insurance product, coverage amount, and policy term. |
| AC-001.2 | The system shall validate mandatory fields before saving the application.                                       |
| AC-001.3 | The system shall generate a unique application reference number when the application is successfully created.   |
| AC-001.4 | The application shall be saved with `DRAFT` status by default.                                                  |
| AC-001.5 | The system shall display a meaningful validation message when required information is missing or invalid.       |

**Example:** An agent creates an application for a customer seeking ₹10 lakh in insurance coverage.

## **US-002: View Policy Application**

Priority: High

**User Story**

As an insurance agent, I want to view a policy application so that I can track its details and current status.

**Acceptance Criteria**

| AC ID    | Acceptance Criteria                                                                                                 |
| -------- | ------------------------------------------------------------------------------------------------------------------- |
| AC-002.1 | The system shall allow an authorized user to retrieve an application using its unique application reference number. |
| AC-002.2 | The system shall display customer details, product information, coverage amount, premium, and application status.   |
| AC-002.3 | The system shall return a meaningful error message when the requested application does not exist.                   |
| AC-002.4 | The system shall prevent unauthorized users from accessing restricted application details.                          |

**Example:** An agent searches for an application and sees that it is currently `UNDER_REVIEW`.

## **US-003: Calculate Premium**

Priority: High

**User Story**

As an insurance agent, I want the system to calculate the premium for a policy application so that I can provide the customer with an estimated insurance cost.

**Acceptance Criteria**

| AC ID    | Acceptance Criteria                                                                                                                          |
| -------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| AC-003.1 | The system shall calculate the premium based on the selected insurance product, coverage amount, policy term, and applicable rating factors. |
| AC-003.2 | The system shall return the calculated premium amount in a valid monetary format.                                                            |
| AC-003.3 | The system shall reject premium calculation requests when mandatory rating information is missing.                                           |
| AC-003.4 | The system shall not calculate a premium when the coverage amount or policy term is invalid.                                                 |
| AC-003.5 | The system shall display the calculated premium to the agent before the application is submitted.                                            |

**Example:** For a selected product and coverage amount, the system calculates and displays an indicative premium of ₹12,500.

Note: The actual premium formula and rating factors will be defined later as business rules.

## **US-004: Submit Policy Application**

Priority: High

**User Story**

As an insurance agent, I want to submit a completed policy application so that it can be reviewed by an underwriter.

**Acceptance Criteria**

| AC ID    | Acceptance Criteria                                                                                                      |
| -------- | ------------------------------------------------------------------------------------------------------------------------ |
| AC-004.1 | The system shall allow an agent to submit an application only when all mandatory information is available.               |
| AC-004.2 | The system shall verify that the premium has been calculated before submission, where required by the product workflow.  |
| AC-004.3 | The system shall change the application status from `DRAFT` to `SUBMITTED` after successful submission.                  |
| AC-004.4 | The system shall record the submission date and time.                                                                    |
| AC-004.5 | The system shall prevent an already submitted application from being submitted again without an allowed workflow action. |
| AC-004.6 | The system shall make the submitted application available for underwriting review.                                       |

**Example:** The agent completes all required details and submits the application. Its status changes from `DRAFT` to `SUBMITTED`.

## **US-005: Approve or Reject Policy Application**

Priority: High

**User Story**

As an underwriter, I want to approve or reject a submitted policy application so that I can make an underwriting decision based on the customer's risk profile.

**Acceptance Criteria**

| AC ID    | Acceptance Criteria                                                                                                                   |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| AC-005.1 | The system shall allow an authorized underwriter to review applications in an eligible status, such as `SUBMITTED` or `UNDER_REVIEW`. |
| AC-005.2 | The system shall allow the underwriter to approve an application and change its status to `APPROVED`.                                 |
| AC-005.3 | The system shall allow the underwriter to reject an application and change its status to `REJECTED`.                                  |
| AC-005.4 | The system shall require a rejection reason when an application is rejected.                                                          |
| AC-005.5 | The system shall record the underwriter's identity, decision, and decision timestamp.                                                 |
| AC-005.6 | The system shall prevent unauthorized users from approving or rejecting applications.                                                 |

**Example:** An underwriter reviews the application, approves it, and the system records the decision in the application audit history.

## **Summary – User Story Coverage**

| User Story | Functionality                 | Primary Actor  |
| ---------- | ----------------------------- | -------------- |
| US-001     | Create policy application     | Agent          |
| US-002     | View policy application       | Agent          |
| US-003     | Calculate premium             | Agent / System |
| US-004     | Submit policy application     | Agent          |
| US-005     | Approve or reject application | Underwriter    |


Use the acceptance criteria later to create:

- JUnit unit tests
- Spring Boot integration tests
- REST API validation tests
- QA test scenarios

This is the important connection in real-world development: **a user story describes business value, acceptance criteria define expected behavior, and test cases verify that behavior.**