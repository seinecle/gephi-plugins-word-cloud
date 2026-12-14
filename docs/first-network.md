# Your first network in Gephi

Open **Window → Gephi assistant for your first steps**. The buttons work offline. If you have a project open, save it before trying a new file. The example creates a separate workspace.

## Who appears with the most other characters?

1. Choose **I don’t have a network yet** → **Try Les Misérables** → **Load example in a new workspace**. Look for **77 characters** and **254 links**. A link means two characters appear together. The book might describe them as enemies.
2. Choose **Recommended guided exploration** → **Try this arrangement**. Watch the circle break up as ForceAtlas2 moves the characters. Check the link count again. It should still be 254.
3. Choose **Count all links**. Find the largest circle. Each link counts once here, however often the pair appears together.
4. Choose **Skip groups** → **Show names**. Zoom in on the largest circle and read its name.

<details>
<summary>Check your answer</summary>

**Valjean has 36 links** in the complete example. Gavroche has 22. Size answers the question about connections. Deciding who matters most to the story takes other evidence.

If you see different counts, check whether you are in the example workspace. If a filter is active, clear it in Gephi and click **Recheck**. Choose **Repeat** on the sizing step to recalculate after changing the visible network.

</details>

To try a second question, choose **Adjust one step → Color the groups → Find and color the groups**. Pick a character. Do all their links end at characters of the same color? A group can have links to other groups. Inspect individual links before deciding what a color means.

## Open a small file and predict the result

Download [messages.csv](messages.csv) or save these three lines as plain UTF-8 text with a `.csv` extension.

```csv
Source,Target,Type
Alice,Bob,Directed
Cara,Bob,Directed
```

Here, a row means the sender wrote to the recipient. **Source** is the sender’s ID. **Target** is the recipient’s ID. Both rows refer to the same Bob.

1. Choose **Change goal → I have a network → Choose a file…** and select the CSV.
2. Choose **Edges table** in Gephi. Look for separate **Source**, **Target** and **Type** columns. If they appear together, set the separator to comma. Keep the arrows and allow Gephi to create missing elements.
3. Read the report. Choose **New workspace** and complete the import. Click **Report read — check the network**. Expect **3 elements and 2 links with arrows**.
4. Choose **Choose a step → Highlight the most linked → Count links coming in**. Bob received two messages. His circle should be largest.
5. Click **Back → Count links going out**. Alice and Cara each sent one message. They should now be equally large, with Bob smaller.

Gephi calls the elements *nodes* and the links *edges*. A name shown on the drawing comes from a **Label**. If you only imported IDs, use **Data Laboratory** to fill in the Label column. See [Gephi’s CSV guide](https://docs.gephi.org/desktop/User_Manual/Import/CSV_Format/) for larger tables.

## When the result looks wrong

| What you see | What to try |
| --- | --- |
| The previous network is still there | Finish the import into a new workspace. Cancelling the file chooser leaves the previous network open. |
| No elements are shown, but the total is positive | Clear the filter in Gephi’s Filters panel, then click **Recheck**. |
| Every circle has the same size | Check whether everyone has the same number of links. Two people joined by one link each have one connection. |
| No incoming or outgoing choice | Check that every link has an arrow. A friendship without a direction has no sender. |
| Colors or sizes look outdated after an edit | Click **Recheck** and revisit the step. Use **Repeat** to recalculate. **Back** only changes the page. |
| Labels overlap | Zoom in or adjust the label size in Gephi. Spreading the elements changes their positions. |
| The guide stopped partway through | Check the drawing and counts. Stop can leave partial changes. Use a saved project to return to an earlier state. |

## Keep your work

Use **File → Save As** to keep an editable Gephi project. For a picture, choose **Export an image**. SVG stays sharp when enlarged. PNG is easy to paste into a slide. Open the saved file and check that the names you need are legible.
