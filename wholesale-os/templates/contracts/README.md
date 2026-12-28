# Contracts go here

This folder is empty on purpose. The system fills in blanks; it does not write contracts.

Ask your Nevada real estate attorney for these, saved as `.txt`, `.md` or `.html`:

| File | What it is |
|---|---|
| `purchase_agreement.txt` | Assignable purchase agreement with your investor and assignment disclosure |
| `assignment.txt` | Assignment of contract: buyer deposit, no re-assignment |
| `jv_agreement.txt` | Joint venture agreement for deals split with another wholesaler |
| `foreclosure_645f.txt` | NRS 645F package for homes with a notice of default |

Put blanks in double braces. These fill themselves in from the deal:

`{{company}}` `{{company_address}}` `{{seller_name}}` `{{property_address}}` `{{apn}}` `{{purchase_price}}`
`{{assignment_fee}}` `{{buyer_deposit}}` `{{signed_date}}` `{{inspection_ends}}` `{{closing_date}}`
`{{title_company}}` `{{buyer_entity}}`

Any other blank is asked for on screen. Then record the approval under Setup. If the file changes afterward,
even by one character, it locks until it is approved again. Files in this folder are never committed to git.
